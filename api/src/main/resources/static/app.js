// =============================================================================
// ChibchaWeb · interfaz web. Solo usa la API REST (nunca la base de datos).
// Todos los errores muestran el "mensaje" que devuelve la API.
// =============================================================================

const MESES = { mensual: 1, trimestral: 3, semestral: 6, anual: 12 };
const $ = (s) => document.querySelector(s);
const cache = { planes: [], clientes: [], sitios: [] };

// ---------- llamada a la API ----------
async function api(metodo, url, cuerpo) {
  const opciones = { method: metodo, headers: {} };
  if (cuerpo !== undefined) {
    opciones.headers["Content-Type"] = "application/json";
    opciones.body = JSON.stringify(cuerpo);
  }
  let resp;
  try {
    resp = await fetch(url, opciones);
  } catch (e) {
    throw new Error("No hay conexión con la API (¿está corriendo en el puerto 8080?)");
  }
  if (resp.status === 204) return null;
  const datos = await resp.json().catch(() => null);
  if (!resp.ok) {
    const err = new Error((datos && datos.mensaje) || resp.statusText);
    err.status = resp.status;
    throw err;
  }
  return datos;
}

// ---------- avisos ----------
let temporizador;
function avisar(tipo, texto) {
  const a = $("#aviso");
  a.className = "aviso " + tipo;
  a.innerHTML = (tipo === "error" ? "<b>✖ Error</b>" : "<b>✔ Listo</b>") + "<span></span>";
  a.querySelector("span").textContent = texto;
  clearTimeout(temporizador);
  temporizador = setTimeout(() => a.classList.add("oculto"), tipo === "error" ? 9000 : 5000);
  a.scrollIntoView({ behavior: "smooth", block: "nearest" });
}
function mostrarError(e) {
  avisar("error", (e.status ? `[HTTP ${e.status}] ` : "") + e.message);
}
// Ejecuta una acción y muestra el error de la API si falla
async function intentar(fn) {
  try { return await fn(); } catch (e) { mostrarError(e); }
}

// ---------- utilidades de formato ----------
const pesos = (v) => v == null ? "" : Number(v).toLocaleString("es-CO", { style: "currency", currency: "COP", maximumFractionDigits: 0 });
const fecha = (v) => v ? String(v).replace("T", " ").slice(0, 16) : "";
const esc = (v) => String(v ?? "").replace(/[&<>"]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c]));
const chip = (v) => `<span class="chip ${esc(v)}">${esc(v)}</span>`;

/** Dibuja una tabla. columnas: [[clave, título, formateador?]]. acciones(fila) devuelve HTML. */
function tabla(destino, filas, columnas, acciones) {
  const cont = typeof destino === "string" ? $(destino) : destino;
  if (!filas || filas.length === 0) { cont.innerHTML = '<div class="tabla-wrap"><div class="vacio">Sin registros</div></div>'; return; }
  if (!columnas) columnas = Object.keys(filas[0]).map((k) => [k, k.replaceAll("_", " ")]);
  const esNum = (k, fmt) => !fmt && typeof filas[0][k] === "number";
  const cab = columnas.map(([k, t, fmt]) => `<th class="${esNum(k, fmt) ? "num" : ""}">${esc(t)}</th>`).join("") + (acciones ? "<th></th>" : "");
  const cuerpo = filas.map((f) => "<tr>" + columnas.map(([k, , fmt]) => {
    const v = f[k];
    const numerico = typeof v === "number" && !fmt;
    return `<td class="${numerico ? "num" : ""}">${fmt ? fmt(v, f) : esc(v)}</td>`;
  }).join("") + (acciones ? `<td>${acciones(f)}</td>` : "") + "</tr>").join("");
  cont.innerHTML = `<div class="tabla-wrap"><table><thead><tr>${cab}</tr></thead><tbody>${cuerpo}</tbody></table></div>`;
}

const datosForm = (form) => Object.fromEntries(new FormData(form).entries());
function opciones(select, items, valor, texto) {
  select.innerHTML = items.map((i) => `<option value="${esc(i[valor])}">${esc(texto(i))}</option>`).join("");
}

// ---------- pestañas ----------
const cargadores = {};
document.querySelectorAll("#menu button").forEach((b) => b.addEventListener("click", () => {
  document.querySelectorAll("#menu button").forEach((x) => x.classList.toggle("activo", x === b));
  document.querySelectorAll(".tab").forEach((t) => t.classList.toggle("visible", t.id === "tab-" + b.dataset.tab));
  if (cargadores[b.dataset.tab]) intentar(cargadores[b.dataset.tab]);
}));

// ---------- catálogos compartidos ----------
async function cargarCatalogos() {
  [cache.planes, cache.clientes] = await Promise.all([api("GET", "/planes"), api("GET", "/clientes")]);
  const nombreCliente = (c) => `${c.id_cliente} · ${c.nombres} ${c.apellidos}`;
  ["#sel-cliente", "#sel-cliente-dom", "#sel-cliente-tk"].forEach((s) => opciones($(s), cache.clientes, "id_cliente", nombreCliente));
  opciones($("#sel-plan"), cache.planes, "num_plan", (p) => `${p.nombre} — ${pesos(p.precio)}/mes`);
  calcularTotal();
}

// ================= CONTRATAR HOSTING (caso principal) =================
function calcularTotal() {
  const plan = cache.planes.find((p) => String(p.num_plan) === $("#sel-plan").value);
  $("#total-hosting").textContent = plan ? pesos(plan.precio * MESES[$("#sel-pago").value]) : "—";
}
$("#sel-plan").addEventListener("change", calcularTotal);
$("#sel-pago").addEventListener("change", calcularTotal);

$("#form-hosting").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const d = datosForm(ev.target);
  intentar(async () => {
    const r = await api("POST", "/hosting/contratar", {
      id_cliente: Number(d.id_cliente), url: d.url, num_plan: Number(d.num_plan),
      plataforma: d.plataforma, plan_pago: d.plan_pago,
    });
    avisar("ok", r.mensaje);
    tabla("#res-hosting", [r], [["num_referencia", "Solicitud"], ["id_sitio", "Sitio"],
      ["num_solicitud_cobro", "Cobro"], ["monto", "Monto", pesos]]);
    ev.target.url.value = "";
  });
});
cargadores.hosting = cargarCatalogos;

// ================= SITIOS =================
cargadores.sitios = async () => {
  const filas = await api("GET", "/sitios/detalle");
  tabla("#tabla-sitios", filas, [["id_sitio", "#"], ["url", "URL"], ["propietario", "Propietario"], ["pais", "País"],
    ["plan", "Plan"], ["plataforma", "Plataforma"], ["plan_pago", "Pago"], ["valor_periodo", "Valor periodo", pesos],
    ["fecha_alta", "Alta", fecha]],
    (f) => `<button class="mini peligro" onclick="eliminarSitio(${f.id_sitio})">Eliminar</button>`);
};
window.eliminarSitio = (id) => intentar(async () => {
  if (!confirm("¿Eliminar el sitio " + id + "?")) return;
  await api("DELETE", "/sitios/" + id);
  avisar("ok", "Sitio " + id + " eliminado");
  cargadores.sitios();
});

// ================= CLIENTES =================
cargadores.clientes = async () => {
  const filas = await api("GET", "/clientes");
  cache.clientes = filas;
  tabla("#tabla-clientes", filas, [["id_cliente", "#"], ["nombres", "Nombres"], ["apellidos", "Apellidos"], ["correo", "Correo"],
    ["pais_nacimiento", "País"], ["franquicia_tarjeta", "Franquicia"], ["tarjeta", "Tarjeta"], ["tarjeta_expiracion", "Vence"]],
    (f) => `<button class="mini peligro" onclick="eliminarCliente(${f.id_cliente})">Eliminar</button>`);
};
window.eliminarCliente = (id) => intentar(async () => {
  if (!confirm("¿Eliminar el cliente " + id + "?")) return;
  await api("DELETE", "/clientes/" + id);
  avisar("ok", "Cliente " + id + " eliminado");
  cargadores.clientes();
});
$("#form-registro").addEventListener("submit", (ev) => {
  ev.preventDefault();
  intentar(async () => {
    const r = await api("POST", "/auth/registro", datosForm(ev.target));
    avisar("ok", `${r.mensaje} (cliente ${r.id_cliente})`);
    ev.target.reset();
    await cargadores.clientes();
    await cargarCatalogos();
  });
});

// ================= PLANES (CRUD) =================
let editandoPlan = null;
cargadores.planes = async () => {
  const filas = await api("GET", "/planes");
  cache.planes = filas;
  tabla("#tabla-planes", filas, [["num_plan", "#"], ["nombre", "Nombre"], ["descripcion", "Descripción"], ["precio", "Precio mensual", pesos]],
    (f) => `<button class="mini" onclick="editarPlan(${f.num_plan})">Editar</button>
            <button class="mini peligro" onclick="eliminarPlan(${f.num_plan})">Eliminar</button>`);
};
window.editarPlan = (id) => intentar(async () => {
  const p = await api("GET", "/planes/" + id);
  const f = $("#form-plan");
  editandoPlan = id;
  f.num_plan.value = p.num_plan; f.num_plan.disabled = true;
  f.nombre.value = p.nombre; f.precio.value = p.precio; f.descripcion.value = p.descripcion || "";
  $("#titulo-form-plan").textContent = "Editar plan " + id;
});
function limpiarPlan() {
  editandoPlan = null;
  const f = $("#form-plan"); f.reset(); f.num_plan.disabled = false;
  $("#titulo-form-plan").textContent = "Nuevo plan";
}
$("#cancelar-plan").addEventListener("click", limpiarPlan);
window.eliminarPlan = (id) => intentar(async () => {
  if (!confirm("¿Eliminar el plan " + id + "?")) return;
  await api("DELETE", "/planes/" + id);
  avisar("ok", "Plan " + id + " eliminado");
  cargadores.planes();
});
$("#form-plan").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const f = ev.target;
  const cuerpo = { num_plan: Number(f.num_plan.value), nombre: f.nombre.value, precio: Number(f.precio.value), descripcion: f.descripcion.value };
  intentar(async () => {
    if (editandoPlan) {
      await api("PUT", "/planes/" + editandoPlan, cuerpo);
      avisar("ok", "Plan " + editandoPlan + " actualizado");
    } else {
      await api("POST", "/planes", cuerpo);
      avisar("ok", "Plan creado");
    }
    limpiarPlan();
    cargadores.planes();
  });
});

// ================= DOMINIOS =================
cargadores.dominios = async () => {
  const [sols, regs] = await Promise.all([api("GET", "/solicitudes?tipo=DOMINIO"), api("GET", "/registradores")]);
  opciones($("#sel-registrador"), regs, "id_registrador", (r) => `${r.nombre}${r.activo ? "" : " (inactivo)"}`);
  if (!cache.clientes.length) await cargarCatalogos();
  tabla("#tabla-dominios", sols, [["num_referencia", "Ref."], ["dominio", "Dominio"], ["id_cliente", "Cliente"], ["acciones", "Acciones"],
    ["estado", "Estado", chip], ["estado_cobro", "Cobro", chip], ["monto", "Monto", pesos], ["fecha_solicitud", "Fecha", fecha]],
    (f) => f.estado === "PENDIENTE" ? `<button class="mini" onclick="enviarDominio(${f.num_referencia})">Enviar</button>` : "");
};
window.enviarDominio = (ref) => intentar(async () => {
  const r = await api("POST", `/dominios/solicitudes/${ref}/enviar`, { id_registrador: Number($("#sel-registrador").value) });
  avisar("ok", r.mensaje);
  const x = $("#xml"); x.textContent = r.xml; x.classList.remove("oculto");
  cargadores.dominios();
});
$("#form-dominio").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const d = datosForm(ev.target);
  intentar(async () => {
    const r = await api("POST", "/dominios/solicitudes", { id_cliente: Number(d.id_cliente), dominio: d.dominio, tipo: d.tipo });
    avisar("ok", `${r.mensaje} · cobro ${pesos(r.monto)}`);
    ev.target.dominio.value = "";
    cargadores.dominios();
  });
});

// ================= TICKETS =================
cargadores.tickets = async () => {
  const p = $("#filtro-prioridad").value;
  const [tks, emps] = await Promise.all([api("GET", "/tickets" + (p ? "?prioridad=" + p : "")), api("GET", "/empleados")]);
  const tecnicos = emps.filter((e) => e.roles.includes("Servicio Técnico"));
  if (!$("#sel-tecnico").options.length) opciones($("#sel-tecnico"), tecnicos, "id_empleado", (e) => `${e.nombres} ${e.apellidos}`);
  if (!cache.clientes.length) await cargarCatalogos();
  await cargarSitiosCliente();
  tabla("#tabla-tickets", tks, [["id_ticket", "#"], ["id_sitio", "Sitio"], ["titulo", "Título"], ["prioridad", "Nivel"],
    ["estado", "Estado", chip], ["fecha_creacion", "Creado", fecha], ["fecha_cierre", "Cerrado", fecha], ["observaciones", "Observaciones"]],
    (f) => f.estado === "Cerrado" ? "" :
      `<button class="mini" onclick="escalarTicket(${f.id_ticket})">Escalar</button>
       <button class="mini" onclick="cerrarTicket(${f.id_ticket})">Cerrar</button>`);
};
$("#filtro-prioridad").addEventListener("change", () => intentar(cargadores.tickets));
window.escalarTicket = (id) => intentar(async () => {
  const t = await api("PUT", `/tickets/${id}/escalar`);
  avisar("ok", `Ticket ${id} escalado al nivel ${t.prioridad}`);
  cargadores.tickets();
});
window.cerrarTicket = (id) => intentar(async () => {
  const obs = prompt("Observaciones para el cliente:");
  if (obs === null) return;
  await api("PUT", `/tickets/${id}/cerrar`, { id_tecnico: Number($("#sel-tecnico").value) || null, observaciones: obs });
  avisar("ok", `Ticket ${id} cerrado`);
  cargadores.tickets();
});
async function cargarSitiosCliente() {
  const id = $("#sel-cliente-tk").value;
  if (!id) return;
  const sitios = await api("GET", `/clientes/${id}/sitios`);
  opciones($("#sel-sitio-tk"), sitios, "id_sitio", (s) => s.url);
}
$("#sel-cliente-tk").addEventListener("change", () => intentar(cargarSitiosCliente));
$("#form-ticket").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const d = datosForm(ev.target);
  intentar(async () => {
    const t = await api("POST", "/tickets/reportar", { id_cliente: Number(d.id_cliente), id_sitio: Number(d.id_sitio),
      titulo: d.titulo, descripcion: d.descripcion });
    avisar("ok", `Ticket ${t.id_ticket} registrado con nivel ${t.prioridad}`);
    ev.target.titulo.value = ""; ev.target.descripcion.value = "";
    cargadores.tickets();
  });
});

// ================= COBROS =================
cargadores.cobros = async () => {
  const e = $("#filtro-cobro").value;
  const filas = await api("GET", "/cobros" + (e ? "?estado=" + e : ""));
  tabla("#tabla-cobros", filas, [["num_solicitud", "#"], ["num_referencia", "Solicitud"], ["tipo", "Tipo"], ["cliente", "Cliente"],
    ["monto", "Monto", pesos], ["estado", "Estado", chip], ["fecha_creacion", "Creado", fecha], ["fecha_pago", "Pagado", fecha]],
    (f) => f.estado === "PENDIENTE" ? `<button class="mini" onclick="pagarCobro(${f.num_solicitud})">Registrar pago</button>` : "");
};
$("#filtro-cobro").addEventListener("change", () => intentar(cargadores.cobros));
window.pagarCobro = (id) => intentar(async () => {
  const r = await api("PUT", `/cobros/${id}/pagar`);
  avisar("ok", r.mensaje);
  cargadores.cobros();
});

// ================= REPORTES =================
document.querySelectorAll("[data-rep]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
  const filas = await api("GET", b.dataset.rep);
  const montos = ["monto_total", "monto_pagado", "monto_pendiente", "total_pendiente"];
  const cols = filas.length ? Object.keys(filas[0]).map((k) => [k, k.replaceAll("_", " "), montos.includes(k) ? pesos : null]) : null;
  tabla("#tabla-reporte", filas, cols);
})));

// ================= ACCESO =================
cargadores.acceso = async () => {
  const filas = await api("GET", "/usuarios");
  tabla("#tabla-usuarios", filas, [["id_usuario", "#"], ["correo", "Correo"], ["nombres", "Nombres"], ["apellidos", "Apellidos"],
    ["intentos_fallidos", "Intentos fallidos"], ["bloqueado", "Bloqueado", (v) => v ? chip("RECHAZADO").replace("RECHAZADO</", "Sí</") : "No"]],
    (f) => f.bloqueado ? `<button class="mini" onclick="desbloquear(${f.id_usuario})">Desbloquear</button>` : "");
};
window.desbloquear = (id) => intentar(async () => {
  await api("PUT", `/usuarios/${id}/desbloquear`);
  avisar("ok", "Usuario " + id + " desbloqueado");
  cargadores.acceso();
});
$("#form-login").addEventListener("submit", (ev) => {
  ev.preventDefault();
  intentar(async () => {
    try {
      const r = await api("POST", "/auth/login", datosForm(ev.target));
      $("#sesion").textContent = `${r.nombre} · ${r.tipo === "CLIENTE" ? "Cliente " + r.id_cliente : r.roles}`;
      avisar("ok", r.mensaje);
    } finally {
      cargadores.acceso(); // refresca los intentos fallidos, haya error o no
    }
  });
});

// Arranque
intentar(cargarCatalogos);
