const { createApp } = Vue;

// Cada requisito da AF entra como um modulo (componente) proprio e uma aba nesta lista.
const ABAS = [
    { id: 'cadastros', titulo: 'Colaboradores e cursos' },
    { id: 'competencias', titulo: 'Avaliação de competências' },
    { id: 'treinamentos', titulo: 'Treinamentos do modelo' },
    { id: 'recomendacao', titulo: 'Recomendação (RAG)' },
    { id: 'agente', titulo: 'Agente de orientação' }
];

const app = createApp({
    data() {
        return { abaAtual: 'cadastros', mensagem: '', mensagemErro: false };
    },
    computed: {
        abasVisiveis() { return ABAS; }
    },
    methods: {
        mostrarMensagem(texto, erro = false) {
            this.mensagem = texto;
            this.mensagemErro = erro;
            clearTimeout(this._timer);
            this._timer = setTimeout(() => { this.mensagem = ''; }, 6000);
        }
    }
});

app.component('cadastros', Cadastros);
app.component('competencias', Competencias);
app.component('treinamentos', Treinamentos);
app.component('recomendacao', Recomendacao);
app.component('agente', Agente);
app.mount('#app');
