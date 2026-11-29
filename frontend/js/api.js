// Cliente HTTP unico do front-end. Toda chamada passa pelo Nginx e chega ao gateway em /api.
// RNF03: o token JWT do login vai no cabecalho Authorization de toda requisicao.
const api = {
    usuario: JSON.parse(sessionStorage.getItem('evoluia.usuario') || 'null'),

    entrar(dados) {
        this.usuario = dados;
        sessionStorage.setItem('evoluia.usuario', JSON.stringify(dados));
    },
    sair() {
        this.usuario = null;
        sessionStorage.removeItem('evoluia.usuario');
        window.location.reload();
    },
    ehGestor() { return this.usuario && this.usuario.papel === 'GESTOR'; },

    async request(caminho, opcoes = {}) {
        const headers = { 'Content-Type': 'application/json', ...(opcoes.headers || {}) };
        if (this.usuario && this.usuario.token) headers.Authorization = `Bearer ${this.usuario.token}`;
        const resposta = await fetch(caminho, { ...opcoes, headers });
        if (resposta.status === 401 && this.usuario && !caminho.startsWith('/api/auth')) {
            this.sair();
        }
        const texto = await resposta.text();
        let corpo = null;
        try { corpo = texto ? JSON.parse(texto) : null; } catch (e) { corpo = texto; }
        if (!resposta.ok) {
            const detalhe = corpo && (corpo.mensagem || corpo.message || corpo.detail || corpo.erro);
            if (resposta.status === 403) throw new Error(detalhe || 'Acesso negado para o seu perfil');
            throw new Error(detalhe || `Erro ${resposta.status} em ${caminho}`);
        }
        return corpo;
    },
    get(caminho) { return this.request(caminho); },
    post(caminho, corpo) { return this.request(caminho, { method: 'POST', body: JSON.stringify(corpo || {}) }); },
    put(caminho, corpo) { return this.request(caminho, { method: 'PUT', body: JSON.stringify(corpo || {}) }); }
};
