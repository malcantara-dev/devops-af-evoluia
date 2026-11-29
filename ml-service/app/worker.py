"""ml-worker: consumidor RabbitMQ que executa os treinamentos do modelo (RNF02).

Fica separado da API de inferencia: um treino pesado nao disputa CPU com as classificacoes, e o
worker pode estar fora do ar sem que nenhum pedido se perca, porque a fila e duravel e o ACK e
manual (so confirmamos depois de publicar o modelo). Uma mensagem invalida vai para a DLQ.
"""
import json
import os
import time

from . import treinamento

RABBIT = os.getenv("RABBITMQ_HOST", "localhost")
FILA = "ml.treinamento.solicitacoes"
FILA_DLQ = "ml.treinamento.solicitacoes.dlq"
# Mesmos argumentos declarados pelo competencia-service: a ordem de subida dos dois nao importa.
ARGUMENTOS_FILA = {"x-dead-letter-exchange": "", "x-dead-letter-routing-key": FILA_DLQ}
PAUSA_POR_ETAPA = float(os.getenv("TREINO_PAUSA_SEGUNDOS", "2"))


class MensagemInvalida(Exception):
    pass


def ler_pedido(corpo: bytes) -> dict:
    try:
        pedido = json.loads(corpo)
        return {"jobId": str(pedido["jobId"]), "semente": int(pedido.get("semente", 42))}
    except (ValueError, KeyError, TypeError) as erro:
        raise MensagemInvalida(f"mensagem de treinamento invalida: {erro}") from erro


def processar(corpo: bytes, pausa: float = None) -> dict:
    pedido = ler_pedido(corpo)
    pausa = PAUSA_POR_ETAPA if pausa is None else pausa
    print(f"[ml-worker] iniciando treinamento {pedido['jobId']}", flush=True)
    metadados = treinamento.treinar(job_id=pedido["jobId"], semente=pedido["semente"], pausa_segundos=pausa)
    print(f"[ml-worker] {pedido['jobId']} concluido: versao {metadados['versao']} "
          f"acuracia {metadados['acuracia']}", flush=True)
    return metadados


def ao_receber(canal, metodo, _propriedades, corpo):
    try:
        processar(corpo)
        canal.basic_ack(delivery_tag=metodo.delivery_tag)
    except MensagemInvalida as erro:
        print(f"[ml-worker] {erro} -> DLQ", flush=True)
        canal.basic_nack(delivery_tag=metodo.delivery_tag, requeue=False)
    except Exception as erro:  # falha no treino: nao perde a mensagem, manda para a DLQ para analise
        print(f"[ml-worker] falha no treinamento: {erro} -> DLQ", flush=True)
        canal.basic_nack(delivery_tag=metodo.delivery_tag, requeue=False)


def declarar_filas(canal):
    canal.queue_declare(queue=FILA_DLQ, durable=True)
    canal.queue_declare(queue=FILA, durable=True, arguments=ARGUMENTOS_FILA)


def consumir():
    import pika

    while True:
        try:
            conexao = pika.BlockingConnection(pika.ConnectionParameters(host=RABBIT, heartbeat=600))
            canal = conexao.channel()
            declarar_filas(canal)
            canal.basic_qos(prefetch_count=1)  # um treino por vez
            canal.basic_consume(queue=FILA, on_message_callback=ao_receber)
            print(f"[ml-worker] aguardando pedidos em {FILA} ({RABBIT})", flush=True)
            canal.start_consuming()
        except Exception as erro:
            print(f"[ml-worker] RabbitMQ indisponivel ({erro}); nova tentativa em 5 s", flush=True)
            time.sleep(5)


if __name__ == "__main__":
    consumir()
