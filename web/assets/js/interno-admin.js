let usuarioSesion = null;
let chartVentasDia = null;
let chartCanal = null;
let chartMetodosPago = null;
let usuariosCache = [];
let usuarioModal = null;

const money = new Intl.NumberFormat('es-PE', {style: 'currency', currency: 'PEN'});

const endpoint = {
    auth: '../AuthController',
    dashboard: '../DashboardController',
    usuario: '../UsuarioController'
};

function qs(id) { return document.getElementById(id); }

function fechaCorta(valor) {
    if (!valor) return '-';
    const fecha = new Date(valor.replace(' ', 'T'));
    if (isNaN(fecha.getTime())) return valor;
    return fecha.toLocaleString('es-PE', {day:'2-digit', month:'2-digit', year:'2-digit', hour:'2-digit', minute:'2-digit'});
}

function horaCorta(valor) {
    if (!valor) return '-';
    const fecha = new Date(valor.replace(' ', 'T'));
    if (isNaN(fecha.getTime())) return '-';
    return fecha.toLocaleTimeString('es-PE', {hour:'2-digit', minute:'2-digit'});
}

function badge(valor) {
    const v = valor || 'NULL';
    return `<span class="badge-status status-${String(v).replaceAll(' ', '_')}">${v}</span>`;
}

function setLoadingRow(tbodyId, colspan, texto = 'Cargando información...') {
    qs(tbodyId).innerHTML = `<tr><td colspan="${colspan}" class="text-center text-muted py-4">${texto}</td></tr>`;
}

function vacioRow(tbodyId, colspan, texto = 'No hay registros para mostrar.') {
    qs(tbodyId).innerHTML = `<tr><td colspan="${colspan}" class="text-center text-muted py-4">${texto}</td></tr>`;
}

async function fetchJson(url, options = {}) {
    const response = await fetch(url, options);
    const data = await response.json();
    if (response.status === 401) {
        window.location.href = 'login.html';
        return null;
    }
    return data;
}

async function verificarSesion() {
    const data = await fetchJson(`${endpoint.auth}?action=session`);
    if (!data || !data.success || data.rol !== 'ADMINISTRADOR') {
        window.location.href = 'login.html';
        return false;
    }

    usuarioSesion = data;
    sessionStorage.setItem('chifaUsuarioInterno', JSON.stringify(data));
    qs('tituloBienvenida').textContent = `¡Bienvenido, ${data.nombresCompletos || data.nombreUsuario}!`;
    qs('subtituloRol').textContent = 'Gerente General / Administrador';
    return true;
}

function setFechaActual() {
    const hoy = new Date();
    qs('fechaActual').value = hoy.toISOString().slice(0,10);
}

function mostrarSeccion(id) {
    document.querySelectorAll('.admin-section').forEach(sec => sec.classList.remove('active-section'));
    document.querySelectorAll('.menu-item').forEach(btn => btn.classList.remove('active'));
    qs(id).classList.add('active-section');
    const btn = document.querySelector(`.menu-item[data-section="${id}"]`);
    if (btn) btn.classList.add('active');

    if (id === 'resumen') cargarResumen();
    if (id === 'pedidos') cargarPedidos();
    if (id === 'ventas') cargarVentas();
    if (id === 'reportes') cargarReportes();
    if (id === 'usuarios') cargarUsuarios();
}

function crearMetricasResumen(t) {
    const datos = [
        ['Ventas del día', money.format(Number(t.ventasDia || 0)), 'Monto emitido hoy', 'S/'],
        ['Pedidos hoy', Number(t.pedidosHoy || 0), 'Total del día', '▣'],
        ['Pendientes', Number(t.pendientes || 0), 'Por atender', '⏱'],
        ['En preparación', Number(t.preparando || 0), 'En cocina', '▤'],
        ['Entregados', Number(t.entregados || 0), 'Completados', '✓'],
        ['Cancelados', Number(t.cancelados || 0), 'Cancelados', '×']
    ];

    qs('metricGrid').innerHTML = datos.map(d => `
        <div class="metric-card">
            <div class="metric-icon">${d[3]}</div>
            <div><small>${d[0]}</small><strong>${d[1]}</strong><span class="trend">${d[2]}</span></div>
        </div>
    `).join('');
}

function renderChartLine(canvasId, chartRef, labels, values, label) {
    const ctx = qs(canvasId);
    if (chartRef) chartRef.destroy();
    return new Chart(ctx, {
        type: 'line',
        data: {labels, datasets: [{label, data: values, tension:.35, fill:false, borderWidth:3, pointRadius:4}]},
        options: {responsive:true, maintainAspectRatio:false, plugins:{legend:{display:false}}, scales:{y:{beginAtZero:true}}}
    });
}

function renderChartDoughnut(canvasId, chartRef, labels, values) {
    const ctx = qs(canvasId);
    if (chartRef) chartRef.destroy();
    return new Chart(ctx, {
        type: 'doughnut',
        data: {labels, datasets: [{data: values}]},
        options: {responsive:true, maintainAspectRatio:false, plugins:{legend:{position:'right'}}}
    });
}

async function cargarResumen() {
    const data = await fetchJson(`${endpoint.dashboard}?action=resumen`);
    if (!data || !data.success) return;

    const resumen = data.data;
    crearMetricasResumen(resumen.tarjetas || {});

    const ventas = resumen.ventasPorDia || [];
    chartVentasDia = renderChartLine('chartVentasDia', chartVentasDia, ventas.map(x => x.etiqueta), ventas.map(x => Number(x.valor)), 'Ventas');

    const canales = resumen.pedidosPorCanal || [];
    chartCanal = renderChartDoughnut('chartCanal', chartCanal, canales.map(x => x.etiqueta), canales.map(x => Number(x.valor)));

    renderPedidosRecientes(resumen.pedidosRecientes || []);
}

function renderPedidosRecientes(lista) {
    qs('contadorPedidosRecientes').textContent = `${lista.length} registros`;
    if (!lista.length) {
        vacioRow('tbodyPedidosRecientes', 7);
        return;
    }
    qs('tbodyPedidosRecientes').innerHTML = lista.map(p => `
        <tr>
            <td>#${p.idPedido}</td>
            <td>${p.cliente || '-'}</td>
            <td>${p.tipoAtencion || '-'}</td>
            <td>${badge(p.estado)}</td>
            <td>${badge(p.estadoPago)}</td>
            <td>${money.format(Number(p.total || 0))}</td>
            <td>${horaCorta(p.fechaPedido)}</td>
        </tr>
    `).join('');
}

function parametrosPedidos(prefix) {
    const params = new URLSearchParams();
    params.append('action', 'pedidos');
    const campos = [
        ['fechaInicio', `filtroInicio${prefix}`],
        ['fechaFin', `filtroFin${prefix}`],
        ['tipoAtencion', `filtroTipo${prefix}`],
        ['metodoPago', `filtroMetodo${prefix}`],
        ['estadoPedido', `filtroEstado${prefix}`]
    ];
    campos.forEach(([k, id]) => {
        const el = qs(id);
        if (el && el.value) params.append(k, el.value);
    });
    return params;
}

async function cargarPedidos(prefix = 'Pedidos') {
    setLoadingRow('tbodyPedidos', 9);
    const params = parametrosPedidos(prefix);
    const data = await fetchJson(`${endpoint.dashboard}?${params.toString()}`);
    if (!data || !data.success) return;
    renderPedidos(data.data || []);
}

function renderPedidos(lista) {
    if (!lista.length) {
        vacioRow('tbodyPedidos', 9);
        return;
    }
    qs('tbodyPedidos').innerHTML = lista.map(p => `
        <tr>
            <td>#${p.idPedido}</td>
            <td>${p.cliente || '-'}</td>
            <td>${p.tipoAtencion || '-'}</td>
            <td>${money.format(Number(p.total || 0))}</td>
            <td>${badge(p.estado)}</td>
            <td>${badge(p.estadoPago)}</td>
            <td>${p.metodoPago || '-'}</td>
            <td>${fechaCorta(p.fechaPedido)}</td>
            <td>${p.observacion || '-'}</td>
        </tr>
    `).join('');
}

async function cargarVentas() {
    setLoadingRow('tbodyVentas', 7);
    const data = await fetchJson(`${endpoint.dashboard}?action=ventas`);
    if (!data || !data.success) return;
    const ventas = data.data.ventas || [];
    const resumen = data.data.resumen || {};

    qs('metricVentas').innerHTML = [
        ['Total emitido', money.format(Number(resumen.totalEmitido || 0)), 'Ventas con boleta emitida', 'S/'],
        ['Boletas emitidas', Number(resumen.emitidas || 0), 'Comprobantes válidos', '✓'],
        ['Boletas anuladas', Number(resumen.anuladas || 0), 'Comprobantes anulados', '×']
    ].map(d => `
        <div class="metric-card"><div class="metric-icon">${d[3]}</div><div><small>${d[0]}</small><strong>${d[1]}</strong><span class="trend">${d[2]}</span></div></div>
    `).join('');

    if (!ventas.length) {
        vacioRow('tbodyVentas', 7);
    } else {
        qs('tbodyVentas').innerHTML = ventas.map(v => `
            <tr><td>${v.comprobante || '-'}</td><td>#${v.idPedido}</td><td>${v.cliente || '-'}</td><td>${v.metodoPago || '-'}</td><td>${money.format(Number(v.total || 0))}</td><td>${badge(v.estado)}</td><td>${fechaCorta(v.fechaEmision)}</td></tr>
        `).join('');
    }

    const metodos = data.data.metodosPago || [];
    chartMetodosPago = renderChartDoughnut('chartMetodosPago', chartMetodosPago, metodos.map(x => x.etiqueta), metodos.map(x => Number(x.valor)));
}

async function cargarReportes() {
    const data = await fetchJson(`${endpoint.dashboard}?action=reportes`);
    if (!data || !data.success) return;
    const r = data.data;
    renderListaReporte('listaProductosVendidos', r.productosMasVendidos || [], 'producto');
    renderListaReporte('listaPedidosEstado', r.pedidosPorEstado || [], 'estado');
    renderListaReporte('listaMetodosPago', r.metodosPago || [], 'método');
    renderListaReporte('listaPedidosCancelados', r.pedidosCancelados || [], 'fecha');
}

function renderListaReporte(id, lista, tipo) {
    const cont = qs(id);
    if (!lista.length) {
        cont.innerHTML = '<p class="text-muted mb-0">No hay datos suficientes para este reporte.</p>';
        return;
    }
    cont.innerHTML = `<div class="report-list">${lista.map(item => `
        <div class="report-row"><strong>${item.etiqueta || `Sin ${tipo}`}</strong><span>${Number(item.valor || 0)}</span></div>
    `).join('')}</div>`;
}

async function cargarUsuarios() {
    qs('tbodyUsuarios').innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">Cargando usuarios...</td></tr>';
    const response = await fetch(`${endpoint.usuario}?action=listar`);
    if (response.status === 401) {
        window.location.href = 'login.html';
        return;
    }
    usuariosCache = await response.json();
    renderUsuarios();
}

function renderUsuarios() {
    if (!usuariosCache.length) {
        vacioRow('tbodyUsuarios', 7);
        return;
    }
    qs('tbodyUsuarios').innerHTML = usuariosCache.map(u => `
        <tr>
            <td>${u.idUsuario}</td>
            <td>${u.nombresCompletos || '-'}</td>
            <td>${u.nombreUsuario || '-'}</td>
            <td>${u.rol || '-'}</td>
            <td>${badge(u.estado)}</td>
            <td>${fechaCorta(u.fechaRegistro)}</td>
            <td class="text-nowrap">
                <button class="btn btn-sm btn-light border" onclick="editarUsuario(${u.idUsuario})">Editar</button>
                <button class="btn btn-sm ${u.estado === 'ACTIVO' ? 'btn-outline-danger' : 'btn-outline-success'}" onclick="cambiarEstadoUsuario(${u.idUsuario})">${u.estado === 'ACTIVO' ? 'Desactivar' : 'Activar'}</button>
            </td>
        </tr>
    `).join('');
}

function limpiarFormUsuario() {
    qs('formUsuario').reset();
    qs('idUsuarioForm').value = '';
    qs('usuarioModalTitle').textContent = 'Crear usuario';
    qs('passwordHint').textContent = 'Mínimo 6 caracteres.';
    qs('contrasenaForm').required = true;
    qs('modalAlert').className = 'alert d-none mt-3 mb-0';
}

window.editarUsuario = function(id) {
    const u = usuariosCache.find(x => Number(x.idUsuario) === Number(id));
    if (!u) return;
    qs('idUsuarioForm').value = u.idUsuario;
    qs('nombresCompletosForm').value = u.nombresCompletos || '';
    qs('nombreUsuarioForm').value = u.nombreUsuario || '';
    qs('contrasenaForm').value = '';
    qs('contrasenaForm').required = false;
    qs('passwordHint').textContent = 'Deja vacío este campo para conservar la contraseña actual.';
    qs('rolForm').value = u.rol || 'MESERO';
    qs('estadoForm').value = u.estado || 'ACTIVO';
    qs('usuarioModalTitle').textContent = 'Editar usuario';
    usuarioModal.show();
};

window.cambiarEstadoUsuario = async function(id) {
    if (!confirm('¿Deseas cambiar el estado de este usuario?')) return;
    const body = new URLSearchParams({action:'cambiarEstado', idUsuario:id});
    const data = await fetchJson(endpoint.usuario, {method:'POST', headers:{'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8'}, body});
    mostrarUsuarioAlert(data?.success ? 'success' : 'danger', data?.message || 'Operación finalizada.');
    cargarUsuarios();
};

async function guardarUsuario(event) {
    event.preventDefault();
    const idUsuario = qs('idUsuarioForm').value;
    const action = idUsuario ? 'actualizar' : 'registrar';
    const body = new URLSearchParams();
    body.append('action', action);
    if (idUsuario) body.append('idUsuario', idUsuario);
    body.append('nombresCompletos', qs('nombresCompletosForm').value.trim());
    body.append('nombreUsuario', qs('nombreUsuarioForm').value.trim());
    body.append('contrasena', qs('contrasenaForm').value.trim());
    body.append('rol', qs('rolForm').value);
    body.append('estado', qs('estadoForm').value);

    const data = await fetchJson(endpoint.usuario, {method:'POST', headers:{'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8'}, body});

    if (!data || !data.success) {
        qs('modalAlert').className = 'alert alert-danger mt-3 mb-0';
        qs('modalAlert').textContent = data?.message || 'No se pudo guardar el usuario.';
        return;
    }

    usuarioModal.hide();
    mostrarUsuarioAlert('success', data.message || 'Usuario guardado.');
    cargarUsuarios();
}

function mostrarUsuarioAlert(tipo, mensaje) {
    const alert = qs('usuarioAlert');
    alert.className = `alert alert-${tipo}`;
    alert.textContent = mensaje;
    setTimeout(() => alert.className = 'alert d-none', 4500);
}

async function cerrarSesion() {
    await fetchJson(`${endpoint.auth}?action=logout`);
    sessionStorage.removeItem('chifaUsuarioInterno');
    window.location.href = 'login.html';
}

function vincularEventos() {
    document.querySelectorAll('.menu-item[data-section], .section-shortcut').forEach(btn => {
        btn.addEventListener('click', () => mostrarSeccion(btn.dataset.section));
    });
    qs('btnSalir').addEventListener('click', cerrarSesion);
    qs('btnActualizar').addEventListener('click', () => mostrarSeccion(document.querySelector('.active-section').id));
    qs('btnAplicarFiltrosResumen').addEventListener('click', async () => {
        mostrarSeccion('pedidos');
        ['Inicio','Fin','Tipo','Metodo','Estado'].forEach(campo => {
            const origen = qs(`filtro${campo}Resumen`);
            const destino = qs(`filtro${campo}Pedidos`);
            if (origen && destino) destino.value = origen.value;
        });
        cargarPedidos('Pedidos');
    });
    qs('btnAplicarFiltrosPedidos').addEventListener('click', () => cargarPedidos('Pedidos'));
    qs('btnRecargarPedidos').addEventListener('click', () => cargarPedidos('Pedidos'));
    qs('btnRecargarVentas').addEventListener('click', cargarVentas);
    qs('btnExportarResumen').addEventListener('click', () => window.print());
    qs('btnImprimirReportes').addEventListener('click', () => window.print());
    qs('btnNuevoUsuario').addEventListener('click', limpiarFormUsuario);
    qs('formUsuario').addEventListener('submit', guardarUsuario);
}

async function iniciarPanel() {
    usuarioModal = new bootstrap.Modal(qs('usuarioModal'));
    setFechaActual();
    vincularEventos();
    const ok = await verificarSesion();
    if (!ok) return;
    await cargarResumen();
}

document.addEventListener('DOMContentLoaded', iniciarPanel);
