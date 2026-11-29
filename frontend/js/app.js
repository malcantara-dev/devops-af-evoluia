const { createApp } = Vue;

// Cada requisito da AF entra como um modulo (componente) proprio e uma aba nesta lista.
// "gestor: true" = aba so para o papel GESTOR (o gateway tambem bloqueia a rota, RNF03).
const ABAS = [
    { id: 'cadastros', titulo: 'Colaboradores e cursos' },
    { id: 'competencias', titulo: 'Avaliação de competências' },
    { id: 'treinamentos', titulo: 'Treinamentos do modelo', gestor: true },
    { id: 'recomendacao', titulo: 'Recomendação (RAG)' },
    { id: 'agente', titulo: 'Agente de orientação' },
    { id: 'auditoria', titulo: 'Auditoria dos agentes', gestor: true }
];

const app = createApp({
    data() {
        return { usuario: api.usuario, abaAtual: 'cadastros', mensagem: '', mensagemErro: false };
    },
    computed: {
        abasVisiveis() { return ABAS.filter(a => !a.gestor || api.ehGestor()); }
    },
    methods: {
        entrou(dados) { this.usuario = dados; this.abaAtual = 'cadastros'; },
        sair() { api.sair(); },
        mostrarMensagem(texto, erro = false) {
            this.mensagem = texto;
            this.mensagemErro = erro;
            clearTimeout(this._timer);
            this._timer = setTimeout(() => { this.mensagem = ''; }, 6000);
        }
    }
});

app.component('login', Login);
app.component('cadastros', Cadastros);
app.component('competencias', Competencias);
app.component('treinamentos', Treinamentos);
app.component('recomendacao', Recomendacao);
app.component('agente', Agente);
app.component('auditoria', Auditoria);
app.mount('#app');
