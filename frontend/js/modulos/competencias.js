// RF02: avaliacao de competencias. O competencia-service chama o ml-service (REST sincrono)
// e devolve o nivel previsto pela regressao logistica, com as probabilidades de cada classe.
const Competencias = {
    emits: ['mensagem'],
    data() {
        return {
            colaboradores: [],
            colaboradorId: '',
            gestor: api.ehGestor(),
            avaliacao: {
                mesesExperiencia: 18, cursosConcluidos: 4, mediaAvaliacoes: 7.5, horasEstudoSemana: 5,
                notaTesteTecnico: 60, conheceRest: true, conheceBancoDados: false
            },
            resultado: null,
            historico: [],
            modelo: null,
            enviando: false
        };
    },
    async mounted() {
        try {
            this.colaboradores = await api.get('/api/usuarios');
            if (this.colaboradores.length && !this.colaboradorId) this.colaboradorId = this.colaboradores[0].id;
            // RNF03: colaborador so avalia a si mesmo; o servico tambem confere pelo token.
            if (!this.gestor) this.colaboradorId = api.usuario.colaboradorId;
            await Promise.all([this.carregarHistorico(), this.carregarModelo()]);
        } catch (e) { this.$emit('mensagem', e.message, true); }
    },
    methods: {
        async avaliar() {
            this.enviando = true;
            try {
                const inicio = performance.now();
                this.resultado = await api.post('/api/competencias/avaliacoes',
                    { colaboradorId: Number(this.colaboradorId), ...this.avaliacao });
                this.resultado.tempoTotalMs = Math.round(performance.now() - inicio);
                await this.carregarHistorico();
                this.$emit('mensagem', `Nível classificado: ${this.resultado.classificacao.nivel}`);
            } catch (e) {
                this.$emit('mensagem', e.message, true);
            } finally {
                this.enviando = false;
            }
        },
        async carregarHistorico() {
            if (!this.colaboradorId) return;
            this.historico = await api.get(`/api/competencias/colaboradores/${this.colaboradorId}/avaliacoes`);
        },
        async carregarModelo() {
            try { this.modelo = await api.get('/api/competencias/modelo'); } catch (e) { this.modelo = null; }
        },
        classeNivel(nivel) {
            return { INICIANTE: 'alerta', INTERMEDIARIO: '', AVANCADO: 'ok' }[nivel] || '';
        },
        pct(valor) { return Math.round((valor || 0) * 100); }
    },
    watch: { colaboradorId() { this.carregarHistorico(); } },
    template: `
    <section class="grade">
        <article class="cartao">
            <h2>Avaliação de competências</h2>
            <p class="dica">RF02 · o nível é classificado por Machine Learning (regressão logística no ml-service).</p>
            <div class="campos">
                <label>Colaborador
                    <select v-model="colaboradorId" :disabled="!gestor">
                        <option v-for="c in colaboradores" :value="c.id">{{ c.id }} - {{ c.nome }}</option>
                    </select>
                </label>
                <label>Meses de experiência <input type="number" min="0" v-model.number="avaliacao.mesesExperiencia"></label>
                <label>Cursos concluídos <input type="number" min="0" v-model.number="avaliacao.cursosConcluidos"></label>
                <label>Média nas avaliações (0-10) <input type="number" min="0" max="10" step="0.1" v-model.number="avaliacao.mediaAvaliacoes"></label>
                <label>Horas de estudo por semana <input type="number" min="0" v-model.number="avaliacao.horasEstudoSemana"></label>
                <label>Nota no teste técnico (0-100) <input type="number" min="0" max="100" v-model.number="avaliacao.notaTesteTecnico"></label>
                <label class="check"><input type="checkbox" v-model="avaliacao.conheceRest"> Conhece APIs REST</label>
                <label class="check"><input type="checkbox" v-model="avaliacao.conheceBancoDados"> Conhece banco de dados</label>
            </div>
            <button :disabled="enviando || !colaboradorId" @click="avaliar">{{ enviando ? 'Classificando...' : 'Classificar nível' }}</button>

            <div v-if="resultado" class="resultado">
                <p>Nível previsto: <span class="selo" :class="classeNivel(resultado.classificacao.nivel)">{{ resultado.classificacao.nivel }}</span>
                   · confiança {{ pct(resultado.classificacao.confianca) }}%</p>
                <div v-for="(p, nivel) in resultado.classificacao.probabilidades" :key="nivel" style="margin:6px 0">
                    <small>{{ nivel }} · {{ pct(p) }}%</small>
                    <div class="barra"><span :style="{ width: pct(p) + '%' }"></span></div>
                </div>
                <small class="dica">Modelo {{ resultado.classificacao.versaoModelo }} · ML {{ resultado.latenciaMs }} ms · ida e volta pelo gateway {{ resultado.tempoTotalMs }} ms</small>
            </div>
        </article>

        <article class="cartao">
            <h2>Histórico do colaborador</h2>
            <p class="dica">Cada avaliação guarda o nível e a versão do modelo que respondeu.</p>
            <table>
                <thead><tr><th>Quando</th><th>Nível</th><th>Confiança</th><th>Modelo</th></tr></thead>
                <tbody>
                    <tr v-for="h in historico" :key="h.id">
                        <td>{{ new Date(h.avaliadoEm).toLocaleString('pt-BR') }}</td>
                        <td><span class="selo" :class="classeNivel(h.classificacao.nivel)">{{ h.classificacao.nivel }}</span></td>
                        <td>{{ pct(h.classificacao.confianca) }}%</td>
                        <td>{{ h.classificacao.versaoModelo }}</td>
                    </tr>
                </tbody>
            </table>
            <h3>Modelo em produção</h3>
            <p v-if="modelo" class="dica">Versão {{ modelo.versao }} · acurácia {{ pct(modelo.acuracia) }}% · F1 macro {{ pct(modelo.f1Macro) }}%
               · {{ modelo.algoritmo }} · dados sintéticos</p>
            <p v-else class="dica">ml-service indisponível no momento.</p>
        </article>
    </section>`
};
