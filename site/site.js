// Simula as três respostas do portão e revela as seções ao rolar.
(() => {
  const E = {
    valido: { titulo: "ENTRADA LIBERADA", nome: "Ana Souza", detalhe: "VIP · TCK-00042" },
    usado: { titulo: "JÁ USADO", nome: "Ana Souza", detalhe: "LIDO ÀS 21:42 · PORTARIA B" },
    invalido: { titulo: "INVÁLIDO", nome: "Assinatura inválida", detalhe: "o QR foi alterado" },
  };
  const reduzido = matchMedia("(prefers-reduced-motion: reduce)").matches;
  const gate = document.getElementById("gate");
  const botoes = document.querySelectorAll(".botoes button");

  function ir(chave) {
    const e = E[chave];
    gate.dataset.estado = chave;
    document.getElementById("titulo").textContent = e.titulo;
    document.getElementById("nome").textContent = e.nome;
    document.getElementById("detalhe").textContent = e.detalhe;
    botoes.forEach((b) => b.setAttribute("aria-pressed", String(b.dataset.ir === chave)));
    if (!reduzido) {
      gate.classList.remove("lendo");
      void gate.offsetWidth;
      gate.classList.add("lendo");
    }
  }

  botoes.forEach((b) => b.addEventListener("click", () => ir(b.dataset.ir)));
  ir("valido");

  if (!reduzido) {
    const ordem = ["usado", "invalido", "valido"];
    let i = 0;
    const timer = setInterval(() => { if (document.activeElement && document.activeElement.closest(".botoes")) { clearInterval(timer); return; } ir(ordem[i++ % 3]); if (i > 5) clearInterval(timer); }, 2600);
    botoes.forEach((b) => b.addEventListener("click", () => clearInterval(timer)));
  }

  const io = new IntersectionObserver((es) => es.forEach((x) => { if (x.isIntersecting) { x.target.classList.add("on"); io.unobserve(x.target); } }), { threshold: 0.15 });
  document.querySelectorAll(".revela").forEach((el) => io.observe(el));
})();
