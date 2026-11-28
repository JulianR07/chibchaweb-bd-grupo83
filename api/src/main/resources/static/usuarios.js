// Gestionador de Usuarios: cuentas, intentos fallidos y desbloqueo.
async function cargar() {
  const u = await api("GET", "/usuarios");
  $("#ind").innerHTML = [["Cuentas", u.length], ["Bloqueadas", u.filter((x) => x.bloqueado).length],
    ["Con intentos fallidos", u.filter((x) => x.intentos_fallidos > 0).length]]
    .map(([t, v]) => `<div class="indicador"><small>${t}</small><b>${v}</b></div>`).join("");
  tabla("#t-usr", u, [["id_usuario", "#"], ["nombres", "Usuario", (v, f) => `<b>${esc(v)} ${esc(f.apellidos)}</b><span class="sub">${esc(f.correo)}</span>`],
    ["telefono", "Teléfono"], ["fecha_registro", "Registrado", fecha], ["intentos_fallidos", "Intentos fallidos", null, 1],
    ["bloqueado", "Estado", (v) => v ? chip("RECHAZADA", "Bloqueada") : chip("VALIDADA", "Activa")]],
    (f) => f.bloqueado || f.intentos_fallidos ? `<button class="mini primario" data-des="${f.id_usuario}">Desbloquear</button>` : "");
  $$("[data-des]").forEach((b) => b.addEventListener("click", () => intentar(async () => {
    await api("PUT", `/usuarios/${b.dataset.des}/desbloquear`);
    avisar("ok", "Cuenta desbloqueada"); await cargar();
  })));
}
proteger("usuarios").then(() => intentar(cargar));
