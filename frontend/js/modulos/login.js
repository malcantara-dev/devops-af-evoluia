// RNF03: login no gateway. O token JWT volta com o papel (COLABORADOR ou GESTOR) e o colaborador.
const Login = {
    emits: ['entrou'],
    data() { return { login: 'ana', senha: '', erro: '', entrando: false }; },
    methods: {
        async entrar() {
            this.entrando = true;
            this.erro = '';
            try {
                const dados = await api.post('/api/auth/login', { login: this.login, senha: this.senha });
                api.entrar(dados);
                this.$emit('entrou', dados);
            } catch (e) { this.erro = e.message; }
            finally { this.entrando = false; }
        }
    },
    template: `
    <section style="max-width:420px;margin:40px auto">
        <article class="cartao">
            <h2>Entrar na EvoluIA</h2>
            <p class="dica">Autenticação no Spring Cloud Gateway (JWT). Usuários de demonstração no README.</p>
            <div class="campos" style="grid-template-columns:1fr">
                <label>Usuário <input v-model="login" autocomplete="username"></label>
                <label>Senha <input type="password" v-model="senha" autocomplete="current-password" @keyup.enter="entrar"></label>
            </div>
            <button :disabled="entrando" @click="entrar">{{ entrando ? 'Entrando...' : 'Entrar' }}</button>
            <p v-if="erro" class="aviso erro" style="margin-top:12px">{{ erro }}</p>
        </article>
    </section>`
};
