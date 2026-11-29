// RF03: recomendacao de cursos com RAG. O orientacao-service recupera trechos dos documentos
// institucionais (ia-service, BM25) e gera a recomendacao com Spring AI, so com cursos do catalogo.
const Recomendacao = {
    emits: ['mensagem'],
    data() {
        return { gestor: api.ehGestor(), colaboradores: [], colaboradorId: '', objetivo: 'Quero trabalhar com microsserviços e mensageria', resultado: null, carregando: false };
    },
    async mounted() {
        try {
            this.colaboradores = await api.get('/api/usuarios');
            if (this.colaboradores.length) this.colaboradorId = this.colaboradores[0].id;
            if (!this.gestor) this.colaboradorId = api.usuario.colaboradorId;
        } catch (e) { this.$emit('mensagem', e.message, true); }
    },
    methods: {
        async recomendar() {
            this.carregando = true;
            try {
                this.resultado = await api.post('/api/orientacao/recomendacoes',
                    { colaboradorId: Number(this.colaboradorId), objetivo: this.objetivo });
            } catch (e) { this.$emit('mensagem', e.message, true); }
            finally { this.carregando = false; }
        }
    },
    template: `
    <section class="grade">
        <article class="cartao">
            <h2>Recomendação de cursos (RAG)</h2>
            <p class="dica">RF03 · recupera trechos dos documentos institucionais e gera a recomendação com Spring AI.</p>
            <div class="campos">
                <label>Colaborador
                    <select v-model="colaboradorId" :disabled="!gestor">
                        <option v-for="c in colaboradores" :value="c.id">{{ c.id }} - {{ c.nome }}</option>
                    </select>
                </label>
                <label>Objetivo de carreira <textarea v-model="objetivo"></textarea></label>
            </div>
            <button :disabled="carregando || !colaboradorId" @click="recomendar">{{ carregando ? 'Consultando documentos...' : 'Recomendar cursos' }}</button>

            <div v-if="resultado" class="resultado">
                <p><span class="selo" :class="resultado.modo === 'LLM' ? 'ok' : 'alerta'">{{ resultado.modo === 'LLM' ? 'Gerado pelo LLM (Spring AI)' : 'Fallback extrativo' }}</span>
                   · nível usado: <strong>{{ resultado.nivel }}</strong></p>
                <p>{{ resultado.resumo }}</p>
                <p v-if="resultado.observacao" class="dica">{{ resultado.observacao }}</p>
                <ul class="lista-limpa">
                    <li v-for="c in resultado.cursos" :key="c.cursoId">
                        <strong>#{{ c.cursoId }} · {{ c.titulo }}</strong><br>
                        <small>{{ c.justificativa }}</small><br>
                        <small class="dica" v-for="f in c.fontes">fonte: {{ f }} </small>
                    </li>
                </ul>
            </div>
        </article>

        <article class="cartao" v-if="resultado">
            <h2>Trechos recuperados</h2>
            <p class="dica">Contexto que fundamentou a resposta (retrieval BM25 no ia-service).</p>
            <ul class="lista-limpa">
                <li v-for="t in resultado.fontes" :key="t.documentoId + t.secao">
                    <strong>{{ t.titulo }}</strong> · {{ t.secao }} <span class="selo">score {{ t.score.toFixed(2) }}</span><br>
                    <small>{{ t.texto }}</small>
                </li>
            </ul>
        </article>
    </section>`
};
