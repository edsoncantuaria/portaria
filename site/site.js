// Language switch (EN default) and the simulated turnstile console.
(() => {
  const PT = {
    nav_label: "Seções", nav_verdict: "Veredito", nav_matrix: "Matriz de conflito", nav_screens: "Telas", lang_label: "Idioma", cta: "Código e APK",
    eyebrow: "ANDROID · PORTARIA DE EVENTOS", h1: "A portaria decide sem depender de rede.",
    lead: "O Barix verifica o QR assinado no aparelho e responde válido, já usado ou inválido. As leituras ficam na fila e sincronizam quando a conexão volta.",
    simulated: "SIMULADO", sim_label: "Simular uma leitura", sim_valid: "Ingresso válido", sim_used: "Já usado (Portaria B · 20:14)", sim_tampered: "QR adulterado",
    latency_note: "Simulação no navegador com dados fictícios. O tempo indicado se refere à verificação da assinatura, não à captura da câmera, e não foi medido em aparelho.",
    matrix_h: "Duas portarias offline · Matriz de conflito",
    matrix_p: "Duas portarias desconectadas não se enxergam: as duas liberam o mesmo QR. Na sincronização, uma regra fixa escolhe uma entrada e mantém a outra registrada.",
    matrix_cap: "Mesmo ingresso lido por duas portarias offline", col_step: "Etapa", gate_a: "Portaria A", gate_b: "Portaria B",
    row_read: "Lê TCK-00042", row_offline: "Veredito offline", allowed: "LIBERADA", row_rule: "Desempate", rule: "Menor horário, depois ID da portaria, depois ID do registro",
    row_after: "Após sincronizar", row_audit: "CSV de auditoria", audit_a: "Entrada contada uma vez", audit_b: "Mantida, sinalizada, não contada",
    trail_h: "Decisão humana deixa rastro",
    t1_h: "Check-in manual com motivo", t1_p: "Liberar pela lista exige um motivo escrito, gravado com operador, portaria e horário.",
    t2_h: "PIN de supervisor para desfazer", t2_p: "Reverter uma entrada pede o PIN do supervisor e um motivo. O registro original permanece.",
    t3_h: "Hash de auditoria no CSV", t3_p: "A exportação leva evento, portaria, horário e um código SHA-256 curto que muda se o arquivo for editado. Não é assinatura.",
    screens_h: "Telas", screens_p: "Capturas dos testes de screenshot do app, com convidados fictícios. A área da câmera é um espaço reservado.",
    s1: "Tela de leitura, tema escuro", s2: "Veredito verde: entrada liberada", s3: "Veredito âmbar: já usado", s4: "Veredito vermelho: ingresso inválido", s5: "Lista de convidados, tema claro",
    final_h: "Compile e abra a portaria.", final_p: "Demonstração com licença MIT. Sem integração com bilheteria ou pagamento.",
  };
  const ES = {
    nav_label: "Secciones", nav_verdict: "Veredicto", nav_matrix: "Matriz de conflictos", nav_screens: "Pantallas", lang_label: "Idioma", cta: "Código y APK",
    eyebrow: "ANDROID · ACCESO A EVENTOS", h1: "La puerta decide sin depender de la red.",
    lead: "Barix verifica el QR firmado en el dispositivo y responde válida, ya usada o no válida. Las lecturas quedan en cola y se sincronizan cuando vuelve la conexión.",
    simulated: "SIMULADO", sim_label: "Simular una lectura", sim_valid: "Entrada válida", sim_used: "Ya usada (Puerta B · 20:14)", sim_tampered: "QR manipulado",
    latency_note: "Simulación en el navegador con datos ficticios. El tiempo indicado se refiere a la verificación de la firma, no a la captura de la cámara, y no se ha medido en un dispositivo.",
    matrix_h: "Dos puertas offline · Matriz de conflictos",
    matrix_p: "Dos puertas desconectadas no se ven entre sí: ambas admiten el mismo QR. Al sincronizar, una regla fija elige una entrada y conserva la otra en el registro.",
    matrix_cap: "La misma entrada leída por dos puertas offline", col_step: "Paso", gate_a: "Puerta A", gate_b: "Puerta B",
    row_read: "Lee TCK-00042", row_offline: "Veredicto offline", allowed: "ADMITIDA", row_rule: "Desempate", rule: "Hora más temprana, luego ID de puerta, luego ID del registro",
    row_after: "Tras sincronizar", row_audit: "CSV de auditoría", audit_a: "Entrada contada una vez", audit_b: "Conservada, marcada, no contada",
    trail_h: "Las decisiones humanas dejan rastro",
    t1_h: "Check-in manual con motivo", t1_p: "Admitir desde la lista exige un motivo escrito, guardado con operador, puerta y hora.",
    t2_h: "PIN de supervisor para deshacer", t2_p: "Revertir una entrada pide el PIN del supervisor y un motivo. El registro original permanece.",
    t3_h: "Hash de auditoría en el CSV", t3_p: "La exportación incluye evento, puerta, hora y un código SHA-256 corto que cambia si el archivo se edita. No es una firma.",
    screens_h: "Pantallas", screens_p: "Capturas de las pruebas de screenshot de la app, con invitados ficticios. El área de la cámara es un marcador.",
    s1: "Pantalla de lectura, tema oscuro", s2: "Veredicto verde: entrada admitida", s3: "Veredicto ámbar: ya usada", s4: "Veredicto rojo: entrada no válida", s5: "Lista de invitados, tema claro",
    final_h: "Compile y abra la puerta.", final_p: "Demostración con licencia MIT. Sin integración con boletería ni pagos.",
  };
  // Console verdicts: [title, name, meta, note] per state.
  const VERDICTS = {
    en: {
      valid: ["ENTRY ALLOWED", "Ana Souza", "VIP · TCK-00042", "Signature verified. Entry queued for sync."],
      used: ["ALREADY USED", "Ana Souza", "VIP · TCK-00042", "First scan at 20:14 at Gate B. Check with the supervisor."],
      tampered: ["INVALID", "Invalid signature", "QR REJECTED", "The QR content was altered."],
    },
    pt: {
      valid: ["ENTRADA LIBERADA", "Ana Souza", "VIP · TCK-00042", "Assinatura verificada. Entrada na fila de sync."],
      used: ["JÁ USADO", "Ana Souza", "VIP · TCK-00042", "Primeira leitura às 20:14 na Portaria B. Confira com o supervisor."],
      tampered: ["INVÁLIDO", "Assinatura inválida", "QR RECUSADO", "O conteúdo do QR foi alterado."],
    },
    es: {
      valid: ["ENTRADA LIBERADA", "Ana Souza", "VIP · TCK-00042", "Firma verificada. Entrada en cola de sync."],
      used: ["YA USADA", "Ana Souza", "VIP · TCK-00042", "Primera lectura a las 20:14 en Puerta B. Consulte al supervisor."],
      tampered: ["NO VÁLIDA", "Firma no válida", "QR RECHAZADO", "El contenido del QR fue alterado."],
    },
  };
  const HTML_LANG = { en: "en", pt: "pt-BR", es: "es" };

  const panel = document.getElementById("console");
  const all = (selector) => document.querySelectorAll(selector);
  const nodes = all("[data-i18n]");
  // English lives in the markup; snapshot it so switching back needs no second copy.
  const EN = {};
  nodes.forEach((n) => (EN[n.dataset.i18n] = n.textContent));
  all("[data-i18n-aria]").forEach((n) => (EN[n.dataset.i18nAria] = n.getAttribute("aria-label")));
  const TEXT = { en: EN, pt: PT, es: ES };

  let lang = "en";

  function show(state) {
    panel.dataset.state = state;
    ["v-title", "v-name", "v-meta", "v-note"].forEach((id, i) => (document.getElementById(id).textContent = VERDICTS[lang][state][i]));
    all("[data-go]").forEach((b) => b.setAttribute("aria-pressed", String(b.dataset.go === state)));
  }

  function setLang(next) {
    lang = TEXT[next] ? next : "en";
    const t = TEXT[lang];
    document.documentElement.lang = HTML_LANG[lang];
    nodes.forEach((n) => (n.textContent = t[n.dataset.i18n]));
    all("[data-i18n-aria]").forEach((n) => n.setAttribute("aria-label", t[n.dataset.i18nAria]));
    all("[data-i18n-alt]").forEach((n) => (n.alt = t[n.dataset.i18nAlt]));
    all("[data-lang]").forEach((b) => b.setAttribute("aria-pressed", String(b.dataset.lang === lang)));
    show(panel.dataset.state);
  }

  all("[data-go]").forEach((b) =>
    b.addEventListener("click", () => {
      show(b.dataset.go);
      // Restarts the CSS animation; reduced motion disables it in the stylesheet.
      panel.classList.remove("scanning");
      void panel.offsetWidth;
      panel.classList.add("scanning");
    }),
  );
  all("[data-lang]").forEach((b) =>
    b.addEventListener("click", () => {
      setLang(b.dataset.lang);
      try { localStorage.setItem("barix-lang", lang); } catch { /* storage blocked: choice lasts for this visit */ }
    }),
  );

  let saved = null;
  try { saved = localStorage.getItem("barix-lang"); } catch { /* storage blocked: keep EN */ }
  if (saved) setLang(saved);
})();
