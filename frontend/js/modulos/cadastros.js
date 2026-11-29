// RF01 (legado da AC1/AC2): cadastro e consulta de colaboradores e cursos, servidos pelo Core.
const Cadastros = {
    emits: ['mensagem'],
    data() {
        return { gestor: api.ehGestor(), colaboradores: [], cursos: [], novoColaborador: '', novoCurso: '' };
    },
    mounted() { this.carregar(); },
    methods: {
        async carregar() {
            try {
                [this.colaboradores, this.cursos] = await Promise.all([api.get('/api/usuarios'), api.get('/api/cursos')]);
            } catch (e) { this.$emit('mensagem', e.message, true); }
        },
        async criarColaborador() {
            if (!this.novoColaborador.trim()) return;
            try {
                await api.post('/api/usuarios', { nome: this.novoColaborador });
                this.novoColaborador = '';
                await this.carregar();
                this.$emit('mensagem', 'Colaborador cadastrado no Core');
            } catch (e) { this.$emit('mensagem', e.message, true); }
        },
        async criarCurso() {
            if (!this.novoCurso.trim()) return;
            try {
                await api.post('/api/cursos', { titulo: this.novoCurso });
                this.novoCurso = '';
                await this.carregar();
                this.$emit('mensagem', 'Curso cadastrado no Core');
            } catch (e) { this.$emit('mensagem', e.message, true); }
        }
    },
    template: `
    <section class="grade">
        <article class="cartao">
            <h2>Colaboradores</h2>
            <p class="dica">Cadastro e consulta (RF01), atendidos pelo Core. Cadastrar é exclusivo do gestor.</p>
            <div class="linha" v-if="gestor">
                <input v-model="novoColaborador" placeholder="Nome do colaborador">
                <button @click="criarColaborador">Cadastrar</button>
            </div>
            <table>
                <thead><tr><th>ID</th><th>Nome</th><th>Plano</th><th>Concluídos</th><th>Créditos</th></tr></thead>
                <tbody>
                    <tr v-for="c in colaboradores" :key="c.id">
                        <td>{{ c.id }}</td><td>{{ c.nome }}</td><td>{{ c.plano }}</td>
                        <td>{{ c.cursosConcluidosComSucesso }}</td><td>{{ c.creditosCursos }}</td>
                    </tr>
                </tbody>
            </table>
        </article>
        <article class="cartao">
            <h2>Cursos</h2>
            <p class="dica">Catálogo usado também pelo RAG e pelo agente.</p>
            <div class="linha" v-if="gestor">
                <input v-model="novoCurso" placeholder="Título do curso">
                <button @click="criarCurso">Cadastrar</button>
            </div>
            <table>
                <thead><tr><th>ID</th><th>Título</th></tr></thead>
                <tbody><tr v-for="c in cursos" :key="c.id"><td>{{ c.id }}</td><td>{{ c.titulo }}</td></tr></tbody>
            </table>
        </article>
    </section>`
};
