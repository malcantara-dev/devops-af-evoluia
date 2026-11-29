// RF04: agentes de IA coordenam orientacao e acompanhamento, com autorizacao do usuario.
// O colaborador escolhe o que o agente pode ler/propor; acoes que alteram dados esperam aprovacao.
const Agente = {
    emits: ['mensagem'],
    data() {
        return {
            gestor: api.ehGestor(), colaboradores: [], colaboradorId: '', objetivo: 'Quero trabalhar com microsserviços e mensageria',
            escopos: [], consentimentos: [], sessao: null, acompanhamentos: [], carregando: false
        };
    },
    async mounted() {
        try {
            const [colaboradores, ferramentas] = await Promise.all([
                api.get('/api/usuarios'), api.get('/api/orientacao/agentes/ferramentas')]);
            this.colaboradores = colaboradores;
            if (colaboradores.length) this.colaboradorId = colaboradores[0].id;
            if (!this.gestor) this.colaboradorId = api.usuario.colaboradorId;
            const vistos = {};
            ferramentas.forEach(f => { vistos[f.escopo] = { escopo: f.escopo, descricao: f.descricaoEscopo, escrita: f.alteraDados }; });
            this.escopos = Object.values(vistos);
            this.consentimentos = this.escopos.map(e => e.escopo);
            await this.carregarAcompanhamentos();
        } catch (e) { this.$emit('mensagem', e.message, true); }
    },
    watch: { colaboradorId() { this.sessao = null; this.carregarAcompanhamentos(); } },
    methods: {
        async iniciar() {
            this.carregando = true;
            try {
                this.sessao = await api.post('/api/orientacao/agentes/sessoes', {
                    colaboradorId: Number(this.colaboradorId), objetivo: this.objetivo, consentimentos: this.consentimentos
                });
            } catch (e) { this.$emit('mensagem', e.message, true); }
            finally { this.carregando = false; }
        },
        async decidir(passo, acao) {
            try {
                this.sessao = await api.post(`/api/orientacao/agentes/sessoes/${this.sessao.id}/passos/${passo.numero}/${acao}`);
                const atualizado = this.sessao.passos.find(p => p.numero === passo.numero);
                this.$emit('mensagem', atualizado.resultado, atualizado.status === 'FALHOU');
                await this.carregarAcompanhamentos();
            } catch (e) { this.$emit('mensagem', e.message, true); }
        },
        async carregarAcompanhamentos() {
            if (!this.colaboradorId) return;
            try { this.acompanhamentos = await api.get(`/api/orientacao/acompanhamentos?colaboradorId=${this.colaboradorId}`); }
            catch (e) { this.acompanhamentos = []; }
        },
        classe(status) {
            return { EXECUTADO: 'ok', APROVADO_E_EXECUTADO: 'ok', AGUARDANDO_APROVACAO: 'alerta', BLOQUEADO: 'erro', REJEITADO: '', FALHOU: 'erro' }[status];
        },
        argumentos(p) {
            const a = p.argumentos || {};
            if (a.cursoTitulo) return `Curso: ${a.cursoTitulo}`;
            if (a.data) return `Check-in em ${new Date(a.data + 'T12:00:00').toLocaleDateString('pt-BR')} · meta: ${a.meta}`;
            if (a.objetivo) return `Objetivo: ${a.objetivo}`;
            return '';
        }
    },
    template: `
    <section class="grade">
        <article class="cartao">
            <h2>Agente de orientação</h2>
            <p class="dica">RF04 · o agente coordenador aciona os agentes de diagnóstico, recomendação e acompanhamento.</p>
            <div class="campos">
                <label>Colaborador
                    <select v-model="colaboradorId" :disabled="!gestor">
                        <option v-for="c in colaboradores" :value="c.id">{{ c.id }} - {{ c.nome }}</option>
                    </select>
                </label>
                <label>Objetivo <textarea v-model="objetivo"></textarea></label>
            </div>
            <h3>O que você autoriza o agente a fazer?</h3>
            <label v-for="e in escopos" :key="e.escopo" class="check" style="display:flex;gap:8px;margin:4px 0">
                <input type="checkbox" :value="e.escopo" v-model="consentimentos">
                <span>{{ e.descricao }} <span v-if="e.escrita" class="selo alerta">pede aprovação</span></span>
            </label>
            <p style="margin-top:12px"><button :disabled="carregando || !colaboradorId" @click="iniciar">{{ carregando ? 'Agentes trabalhando...' : 'Iniciar orientação' }}</button></p>

            <h3>Acompanhamentos agendados</h3>
            <ul class="lista-limpa">
                <li v-for="a in acompanhamentos" :key="a.id">{{ new Date(a.data + 'T12:00:00').toLocaleDateString('pt-BR') }} · {{ a.meta }}</li>
                <li v-if="!acompanhamentos.length" class="dica">Nenhum check-in agendado ainda.</li>
            </ul>
        </article>

        <article class="cartao" v-if="sessao">
            <h2>Plano do agente</h2>
            <p><span class="selo" :class="sessao.modo === 'LLM' ? 'ok' : 'alerta'">{{ sessao.modo === 'LLM' ? 'Planejado pelo LLM (Spring AI)' : 'Plano padrão (fallback)' }}</span>
               <span class="selo" :class="sessao.status === 'CONCLUIDA' ? 'ok' : 'alerta'">{{ sessao.status }}</span></p>
            <p>{{ sessao.mensagem }}</p>
            <ul class="lista-limpa">
                <li v-for="p in sessao.passos" :key="p.numero">
                    <span class="selo">{{ p.agente }}</span> <strong>{{ p.ferramenta }}</strong>
                    <span class="selo" :class="classe(p.status)">{{ p.status }}</span><br>
                    <small>{{ argumentos(p) }}</small><br>
                    <small class="dica">{{ p.justificativa }} → {{ p.resultado }}</small>
                    <div v-if="p.status === 'AGUARDANDO_APROVACAO'" class="linha" style="margin-top:6px">
                        <button @click="decidir(p, 'aprovar')">Aprovar</button>
                        <button class="perigo" @click="decidir(p, 'rejeitar')">Rejeitar</button>
                    </div>
                </li>
            </ul>
        </article>
    </section>`
};
