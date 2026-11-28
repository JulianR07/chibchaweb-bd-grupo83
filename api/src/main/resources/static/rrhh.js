// Recursos humanos (Gestionador de Empleados): crear y consultar empleados.
const ROLES = ["Servicio Técnico", "Contador", "Gestionador de Clientes", "Gestionador de Empleados",
  "Gestionador de Usuarios", "Distribuidor", "Empleado", "Administrador"];
$("#roles").innerHTML = ROLES.map((r) => `<label><input type="checkbox" value="${r}"> ${r}</label>`).join("");

async function cargar() {
  const e = await api("GET", "/empleados");
  tabla("#t-emp", e, [["id_empleado", "#"], ["nombres", "Empleado", (v, f) => `<b>${esc(v)} ${esc(f.apellidos)}</b><span class="sub">${esc(f.correo)}</span>`],
    ["cedula", "Cédula"], ["edad", "Edad", null, 1], ["roles", "Roles", (v) => v.map((r) => chip("", r)).join(" ")]]);
}
$("#f-emp").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const d = datosForm(ev.target);
  d.edad = Number(d.edad);
  d.roles = $$("#roles input:checked").map((c) => c.value);
  intentar(async () => {
    const e = await api("POST", "/empleados", d);
    avisar("ok", `Empleado ${e.nombres} ${e.apellidos} registrado (#${e.id_empleado})`);
    ev.target.reset(); await cargar();
  });
});
proteger("rrhh").then(() => intentar(cargar));
