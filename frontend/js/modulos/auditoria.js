// RNF03: trilha de auditoria dos agentes (exclusiva do gestor). Cada decisao do guardiao de
// ferramentas fica registrada: quem, qual ferramenta, permitida/negada/aprovada e por que.
const Auditoria = {
    emits: ['mensagem'],
    data() { return { registros: [], protecao: null }; },
    mounted() { this.carregar(); },
    methods: {
        async carregar() {
            try {
                const dados = await api.get('/api/orientacao/auditoria');
                this.registros = dados.registros;
                this.protecao = dados.protecaoLlm;
            } catch (e) { this.$emit('mensagem', e.message, true); }
        },
        classe(decisao) {
            if (decisao === 'NEGADA' || decisao === 'FALHOU') return 'erro';
            if (decisao === 'PRECISA_APROVACAO') return 'alerta';
            return 'ok';
        }
    },
    template: `
    <section>
        <article class="cartao">
            <h2>Auditoria dos agentes</h2>
            <p class="dica">RNF03 · o LLM só propõe; o guardião de ferramentas decide por papel, dono do dado e consentimento.</p>
            <p v-if="protecao">Proteção antes do LLM externo:
                <span class="selo">{{ protecao.dadosPessoaisMascarados }} dado(s) pessoal(is) mascarado(s)</span>
                <span class="selo">{{ protecao.instrucoesSuspeitasRemovidas }} instrução(ões) suspeita(s) removida(s)</span>
                <button class="secundario" @click="carregar">Atualizar</button></p>
            <table>
                <thead><tr><th>Quando</th><th>Usuário</th><th>Colaborador</th><th>Ferramenta</th><th>Decisão</th><th>Motivo</th></tr></thead>
                <tbody>
                    <tr v-for="r in registros" :key="r.id">
                        <td><small>{{ new Date(r.quando).toLocaleString('pt-BR') }}</small></td>
                        <td>{{ r.login }} <small class="dica">{{ r.papel }}</small></td>
                        <td>#{{ r.colaboradorId }}</td>
                        <td><small>{{ r.ferramenta }}</small></td>
                        <td><span class="selo" :class="classe(r.decisao)">{{ r.decisao }}</span></td>
                        <td><small>{{ r.motivo }}</small></td>
                    </tr>
                </tbody>
            </table>
        </article>
    </section>`
};
