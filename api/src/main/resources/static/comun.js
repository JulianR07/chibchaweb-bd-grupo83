// =============================================================================
// ChibchaWeb · funciones comunes a todas las páginas
// - Guarda la sesión (token) del usuario y la envía en cada llamada a la API.
// - Cada página llama a proteger("area") para exigir sesión y el rol correcto.
// =============================================================================

/** Áreas del sistema: página, nombre en el menú y roles que pueden entrar. */
const AREAS = [
  { id: "cliente", pagina: "cliente.html", nombre: "Mi cuenta", roles: ["CLIENTE"], soloCliente: true },
  { id: "admin", pagina: "admin.html", nombre: "Administración", roles: ["Administrador"] },
  { id: "soporte", pagina: "soporte.html", nombre: "Soporte técnico", roles: ["Servicio Técnico"] },
  { id: "rrhh", pagina: "rrhh.html", nombre: "Recursos humanos", roles: ["Gestionador de Empleados"] },
  { id: "clientes", pagina: "clientes.html", nombre: "Clientes", roles: ["Gestionador de Clientes"] },
  { id: "usuarios", pagina: "usuarios.html", nombre: "Usuarios", roles: ["Gestionador de Usuarios"] },
  { id: "cobros", pagina: "cobros.html", nombre: "Cobros", roles: ["Contador"] },
];

const $ = (s, raiz = document) => raiz.querySelector(s);
const $$ = (s, raiz = document) => [...raiz.querySelectorAll(s)];

// ---------- sesión ----------
const Sesion = {
  leer() { try { return JSON.parse(localStorage.getItem("cw_sesion")); } catch { return null; } },
  guardar(s) { try { localStorage.setItem("cw_sesion", JSON.stringify(s)); } catch { /* sin almacenamiento */ } },
  borrar() { try { localStorage.removeItem("cw_sesion"); } catch { /* nada */ } },
};

function puedeEntrar(sesion, area) {
  if (!sesion) return false;
  if (area.soloCliente) return sesion.roles.includes("CLIENTE");
  return sesion.roles.includes("Administrador") || area.roles.some((r) => sesion.roles.includes(r));
}
function areasDe(sesion) { return AREAS.filter((a) => puedeEntrar(sesion, a)); }
function paginaInicial(sesion) { const a = areasDe(sesion)[0]; return a ? a.pagina : "index.html"; }

// ---------- API ----------
async function api(metodo, url, cuerpo) {
  const s = Sesion.leer();
  const opciones = { method: metodo, headers: {} };
  if (s && s.token) opciones.headers.Authorization = "Bearer " + s.token;
  if (cuerpo !== undefined) { opciones.headers["Content-Type"] = "application/json"; opciones.body = JSON.stringify(cuerpo); }
  let resp;
  try { resp = await fetch(url, opciones); }
  catch { throw new Error("No hay conexión con el servidor. ¿Está abierta la ventana de la API?"); }
  if (resp.status === 204) return null;
  const datos = await resp.json().catch(() => null);
  if (resp.status === 401 && !url.startsWith("/auth/login")) {
    Sesion.borrar();
    location.href = "index.html?expirada=1";
    throw new Error("Sesión expirada");
  }
  if (!resp.ok) { const e = new Error((datos && datos.mensaje) || resp.statusText); e.status = resp.status; throw e; }
  return datos;
}

// ---------- avisos ----------
let temporizadorAviso;
function avisar(tipo, texto) {
  let a = $("#aviso");
  if (!a) { a = document.createElement("div"); a.id = "aviso"; document.body.appendChild(a); }
  a.className = "aviso " + tipo;
  a.innerHTML = `<b>${tipo === "error" ? "✖" : "✔"}</b><span></span>`;
  a.querySelector("span").textContent = texto;
  clearTimeout(temporizadorAviso);
  temporizadorAviso = setTimeout(() => a.classList.add("oculto"), tipo === "error" ? 8000 : 5000);
}
async function intentar(fn) {
  try { return await fn(); } catch (e) { if (e.message !== "Sesión expirada") avisar("error", e.message); }
}

// ---------- formato ----------
const pesos = (v) => v == null ? "—" : Number(v).toLocaleString("es-CO", { style: "currency", currency: "COP", maximumFractionDigits: 0 });
const fecha = (v) => v ? new Date(v).toLocaleString("es-CO", { dateStyle: "medium", timeStyle: "short" }) : "—";
const soloFecha = (v) => v ? new Date(v + (String(v).length === 10 ? "T00:00" : "")).toLocaleDateString("es-CO", { dateStyle: "medium" }) : "—";
const esc = (v) => String(v ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

/** Texto amigable para los estados de la BD. */
const ETIQUETAS = { PENDIENTE: "En espera", VALIDADA: "Activa", ENVIADA: "Aceptada", RECHAZADA: "Rechazada",
  PAGADO: "Pagado", RECHAZADO: "Anulado" };
const COLORES = { PENDIENTE: "amarillo", Abierto: "amarillo", "En progreso": "azul", VALIDADA: "verde", ENVIADA: "verde",
  PAGADO: "verde", Cerrado: "gris", RECHAZADA: "rojo", RECHAZADO: "rojo" };
const chip = (v, texto) => `<span class="chip ${COLORES[v] || "gris"}">${esc(texto || ETIQUETAS[v] || v)}</span>`;
const nivel = (n) => `<span class="nivel n${n}">Nivel ${n}</span>`;

/** Tabla. columnas: [[clave, título, formateador?, "num"?]]. acciones(fila) devuelve HTML. */
function tabla(destino, filas, columnas, acciones, vacio = "No hay registros todavía") {
  const cont = typeof destino === "string" ? $(destino) : destino;
  if (!filas || !filas.length) { cont.innerHTML = `<div class="vacio">${esc(vacio)}</div>`; return; }
  const cab = columnas.map(([, t, , n]) => `<th class="${n ? "num" : ""}">${esc(t)}</th>`).join("") + (acciones ? "<th></th>" : "");
  const cuerpo = filas.map((f) => "<tr>" + columnas.map(([k, , fmt, n]) =>
    `<td class="${n ? "num" : ""}">${fmt ? fmt(f[k], f) : esc(f[k])}</td>`).join("") +
    (acciones ? `<td class="acciones">${acciones(f)}</td>` : "") + "</tr>").join("");
  cont.innerHTML = `<div class="tabla-wrap"><table><thead><tr>${cab}</tr></thead><tbody>${cuerpo}</tbody></table></div>`;
}

const datosForm = (f) => Object.fromEntries(new FormData(f).entries());
function opciones(select, items, valor, texto, vacio) {
  select.innerHTML = (vacio ? `<option value="">${esc(vacio)}</option>` : "") +
    items.map((i) => `<option value="${esc(i[valor])}">${esc(texto(i))}</option>`).join("");
}

/** Ventana de diálogo con formulario. Devuelve los datos del formulario o null si se cancela. */
function dialogo(titulo, htmlCampos, textoBoton = "Guardar") {
  return new Promise((resolver) => {
    const d = document.createElement("dialog");
    d.className = "dialogo";
    d.innerHTML = `<form method="dialog"><h3>${esc(titulo)}</h3><div class="campos">${htmlCampos}</div>
      <div class="botones"><button value="cancelar" formnovalidate>Cancelar</button>
      <button value="ok" class="primario">${esc(textoBoton)}</button></div></form>`;
    document.body.appendChild(d);
    const f = d.querySelector("form");
    d.addEventListener("close", () => { const ok = d.returnValue === "ok"; const v = datosForm(f); d.remove(); resolver(ok ? v : null); });
    d.showModal();
  });
}
function verEnDialogo(titulo, html) {
  const d = document.createElement("dialog");
  d.className = "dialogo ancho";
  d.innerHTML = `<form method="dialog"><h3>${esc(titulo)}</h3><div>${html}</div><div class="botones"><button class="primario">Cerrar</button></div></form>`;
  document.body.appendChild(d);
  d.addEventListener("close", () => d.remove());
  d.showModal();
  return d;
}

// ---------- pestañas internas de una página ----------
function pestanas(alCambiar) {
  $$(".subnav button").forEach((b) => b.addEventListener("click", () => {
    $$(".subnav button").forEach((x) => x.classList.toggle("activo", x === b));
    $$(".panel").forEach((p) => p.classList.toggle("visible", p.id === "p-" + b.dataset.p));
    if (alCambiar) intentar(() => alCambiar(b.dataset.p));
  }));
}

// ---------- protección de páginas ----------
/**
 * Exige sesión y que el rol pueda entrar al área. Pinta el encabezado con
 * las áreas permitidas y el botón Salir. Devuelve la sesión.
 */
async function proteger(idArea) {
  let s = Sesion.leer();
  if (!s) { location.href = "index.html"; return new Promise(() => {}); }
  try { s = { ...s, ...(await api("GET", "/auth/yo")) }; Sesion.guardar(s); }
  catch (e) { return new Promise(() => {}); }
  const area = AREAS.find((a) => a.id === idArea);
  if (!puedeEntrar(s, area)) { location.href = paginaInicial(s); return new Promise(() => {}); }

  const enlaces = areasDe(s).map((a) =>
    `<a href="${a.pagina}" class="${a.id === idArea ? "activo" : ""}">${esc(a.nombre)}</a>`).join("");
  const rol = s.tipo === "CLIENTE" ? "Cliente" : s.roles.join(" · ");
  const h = document.createElement("header");
  h.className = "barra";
  h.innerHTML = `<a class="marca" href="${paginaInicial(s)}"><span class="logo">◆</span> ChibchaWeb</a>
    <nav class="areas">${enlaces}</nav>
    <div class="usuario"><div><b>${esc(s.nombre)}</b><small>${esc(rol)}</small></div>
    <button id="salir" class="salir">Salir</button></div>`;
  document.body.prepend(h);
  $("#salir").addEventListener("click", async () => {
    try { await api("POST", "/auth/logout"); } catch { /* ignora */ }
    Sesion.borrar(); location.href = "index.html";
  });
  document.body.classList.add("listo");
  return s;
}
