// Cliente HTTP unico do front-end. Toda chamada passa pelo Nginx e chega ao gateway em /api.
const api = {
    async request(caminho, opcoes = {}) {
        const headers = { 'Content-Type': 'application/json', ...(opcoes.headers || {}) };
        const resposta = await fetch(caminho, { ...opcoes, headers });
        const texto = await resposta.text();
        let corpo = null;
        try { corpo = texto ? JSON.parse(texto) : null; } catch (e) { corpo = texto; }
        if (!resposta.ok) {
            const detalhe = corpo && (corpo.mensagem || corpo.message || corpo.detail || corpo.erro);
            throw new Error(detalhe || `Erro ${resposta.status} em ${caminho}`);
        }
        return corpo;
    },
    get(caminho) { return this.request(caminho); },
    post(caminho, corpo) { return this.request(caminho, { method: 'POST', body: JSON.stringify(corpo || {}) }); },
    put(caminho, corpo) { return this.request(caminho, { method: 'PUT', body: JSON.stringify(corpo || {}) }); }
};
