// RF05: acompanhar as solicitacoes de treinamento do modelo. O pedido volta 202 na hora (RNF02);
// o andamento chega depois, por eventos que o ml-worker publica no RabbitMQ.
const Treinamentos = {
    emits: ['mensagem'],
    data() {
        return { lista: [], selecionada: null, motivo: 'Novas avaliações de competência do trimestre', timer: null };
    },
    computed: {
        temAtivos() { return this.lista.some(t => !['CONCLUIDA', 'FALHOU'].includes(t.status)); }
    },
    async mounted() {
        await this.carregar();
        this.timer = setInterval(() => { if (this.temAtivos || this.selecionadaAtiva()) this.carregar(); }, 2000);
    },
    unmounted() { clearInterval(this.timer); },
    methods: {
        selecionadaAtiva() {
            return this.selecionada && !['CONCLUIDA', 'FALHOU'].includes(this.selecionada.status);
        },
        async carregar() {
            try {
                this.lista = await api.get('/api/treinamentos');
                if (this.selecionada) this.selecionada = await api.get(`/api/treinamentos/${this.selecionada.id}`);
            } catch (e) { this.$emit('mensagem', e.message, true); }
        },
        async solicitar() {
            try {
                const criada = await api.post('/api/treinamentos', { solicitante: 'gestor', motivo: this.motivo });
                this.$emit('mensagem', `Pedido aceito (202) com status ${criada.status}. O treino segue em segundo plano.`);
                this.selecionada = criada;
                await this.carregar();
            } catch (e) { this.$emit('mensagem', e.message, true); }
        },
        async abrir(t) {
            this.selecionada = await api.get(`/api/treinamentos/${t.id}`);
        },
        classe(status) {
            return { RECEBIDA: 'alerta', NA_FILA: 'alerta', EM_TREINAMENTO: '', CONCLUIDA: 'ok', FALHOU: 'erro' }[status];
        },
        hora(iso) { return iso ? new Date(iso).toLocaleTimeString('pt-BR') : '-'; },
        pct(v) { return v == null ? '-' : Math.round(v * 100) + '%'; }
    },
    template: `
    <section class="grade">
        <article class="cartao">
            <h2>Treinamentos do modelo</h2>
            <p class="dica">RF05 + RNF02 · o pedido é aceito mesmo com o ML fora do ar; o andamento chega por eventos do RabbitMQ.</p>
            <div class="linha">
                <input v-model="motivo" placeholder="Motivo do retreinamento">
                <button @click="solicitar">Solicitar treinamento</button>
            </div>
            <table>
                <thead><tr><th>Pedido</th><th>Status</th><th>Progresso</th><th>Modelo</th></tr></thead>
                <tbody>
                    <tr v-for="t in lista" :key="t.id" @click="abrir(t)" style="cursor:pointer">
                        <td><small>{{ t.id.slice(0, 8) }}</small><br><small class="dica">{{ hora(t.criadaEm) }}</small></td>
                        <td><span class="selo" :class="classe(t.status)">{{ t.status }}</span></td>
                        <td style="min-width:120px"><div class="barra"><span :style="{ width: t.progresso + '%' }"></span></div>
                            <small>{{ t.progresso }}% · {{ t.etapaAtual || 'aguardando o worker' }}</small></td>
                        <td><small>{{ t.versaoModelo || '-' }}</small></td>
                    </tr>
                </tbody>
            </table>
        </article>

        <article class="cartao" v-if="selecionada">
            <h2>Acompanhamento</h2>
            <p class="dica">Pedido {{ selecionada.id }} · {{ selecionada.motivo }}</p>
            <p><span class="selo" :class="classe(selecionada.status)">{{ selecionada.status }}</span>
               · tentativas de publicação no broker: {{ selecionada.tentativasDePublicacao }}</p>
            <div class="barra"><span :style="{ width: selecionada.progresso + '%' }"></span></div>
            <p v-if="selecionada.status === 'RECEBIDA'" class="dica">RabbitMQ indisponível: o pedido está guardado no outbox e será reenviado automaticamente.</p>
            <p v-if="selecionada.status === 'NA_FILA'" class="dica">Mensagem durável na fila ml.treinamento.solicitacoes, esperando o ml-worker.</p>
            <p v-if="selecionada.status === 'CONCLUIDA'">Nova versão <strong>{{ selecionada.versaoModelo }}</strong>
               · acurácia {{ pct(selecionada.acuracia) }} · F1 macro {{ pct(selecionada.f1Macro) }}</p>
            <p v-if="selecionada.mensagem" class="aviso erro">{{ selecionada.mensagem }}</p>
            <h3>Linha do tempo</h3>
            <ul class="lista-limpa">
                <li><small>{{ hora(selecionada.criadaEm) }}</small> · Pedido recebido pelo competencia-service</li>
                <li v-for="(e, i) in selecionada.historico" :key="i">
                    <small>{{ hora(e.ocorridoEm) }}</small> · <span class="selo" :class="classe(e.status)">{{ e.status }}</span>
                    {{ e.progresso }}% · {{ e.etapa }}
                </li>
            </ul>
        </article>
    </section>`
};
