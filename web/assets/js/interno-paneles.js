const API = {
    auth: '../AuthController',
    panel: '../PanelInternoController',
    pedido: '../PedidoController'
};

const panelActual = document.body.dataset.panel;
let sesionActual = null;
let datosPanel = null;
let pedidoSeleccionado = null;
let productosMesero = [];
let carritoMesa = [];

const sol = new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' });

function s(v, fallback = '') { return v === null || v === undefined || v === '' ? fallback : v; }
function money(v) { return sol.format(Number(v || 0)); }
function estadoClass(v) { return `status-${String(v || 'NULL').replaceAll('_','_')}`; }
function badge(v) { return `<span class="badge-status ${estadoClass(v)}">${s(v,'-')}</span>`; }
function fechaCorta(v) { return v ? String(v).substring(0, 16).replace('T',' ') : '-'; }
function escapeHtml(txt){ return String(txt ?? '').replace(/[&<>'"]/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;',"'":'&#39;','"':'&quot;'}[c])); }

async function jsonFetch(url, options = {}) {
    const res = await fetch(url, options);
    const txt = await res.text();
    let data = {};
    try { data = txt ? JSON.parse(txt) : {}; } catch (e) { data = { success:false, message: txt || 'Respuesta no válida' }; }
    if (!res.ok) {
        throw new Error(data.message || `Error HTTP ${res.status}`);
    }
    return data;
}

function formBody(data) {
    const p = new URLSearchParams();
    Object.entries(data).forEach(([k,v]) => {
        if (v !== undefined && v !== null) p.append(k, v);
    });
    return p;
}

async function verificarSesion(rolesPermitidos) {
    const data = await jsonFetch(`${API.auth}?action=session`);
    if (!data.success) {
        location.href = 'login.html';
        return null;
    }
    sesionActual = data;
    const rol = String(data.rol || '').toUpperCase();
    const permitidos = rolesPermitidos.map(r => r.toUpperCase());
    if (!permitidos.includes(rol) && rol !== 'ADMINISTRADOR') {
        location.href = data.redirectUrl || 'login.html';
        return null;
    }
    const nombre = document.querySelector('[data-user-name]');
    const rolNode = document.querySelector('[data-user-role]');
    if (nombre) nombre.textContent = data.nombresCompletos || data.nombreUsuario || 'Usuario';
    if (rolNode) rolNode.textContent = rol;
    return data;
}

async function cerrarSesion() {
    await fetch(`${API.auth}?action=logout`);
    location.href = 'login.html';
}

function mostrarMensaje(msg, tipo = 'info') {
    const box = document.getElementById('panelMensaje');
    if (!box) { alert(msg); return; }
    box.className = `alert alert-${tipo} py-2 px-3 mb-3`;
    box.textContent = msg;
    box.classList.remove('d-none');
    setTimeout(() => box.classList.add('d-none'), 3500);
}

async function actualizarEstadoPedido(idPedido, estado) {
    const data = await jsonFetch(`${API.pedido}?action=actualizarEstadoPedido`, {
        method: 'POST',
        headers: {'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8'},
        body: formBody({idPedido, estado})
    });
    if (!data.success) throw new Error(data.message || 'No se pudo actualizar el pedido');
    return data;
}

async function actualizarEstadoPago(idPedido, estadoPago) {
    const data = await jsonFetch(`${API.pedido}?action=actualizarEstadoPago`, {
        method: 'POST',
        headers: {'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8'},
        body: formBody({idPedido, estadoPago})
    });
    if (!data.success) throw new Error(data.message || 'No se pudo actualizar el pago');
    return data;
}

async function confirmarPago(idPedido, metodoPago, montoRecibido) {
    const data = await jsonFetch(`${API.pedido}?action=confirmarPago`, {
        method: 'POST',
        headers: {'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8'},
        body: formBody({idPedido, metodoPago, montoRecibido})
    });
    if (!data.success) throw new Error(data.message || 'No se pudo confirmar el pago');
    return data;
}

async function cargarPanel(action) {
    const data = await jsonFetch(`${API.panel}?action=${action}`);
    if (!data.success) throw new Error(data.message || 'No se pudo cargar el panel');
    return data.data;
}

function renderMetricas(containerId, metricas) {
    const cont = document.getElementById(containerId);
    if (!cont) return;
    cont.innerHTML = metricas.map(m => `
        <div class="metric-card internal-metric">
            <div class="metric-icon">${m.icon || '•'}</div>
            <div><small>${m.label}</small><strong>${m.value}</strong><span class="trend">${m.sub || ''}</span></div>
        </div>
    `).join('');
}

function filasDetalles(detalles = []) {
    if (!detalles.length) return '<p class="small-muted mb-0">Sin productos registrados.</p>';
    return `<div class="detail-list">${detalles.map(d => `
        <div class="detail-row">
            <span>${escapeHtml(d.producto)}</span>
            <b>x${d.cantidad}</b>
            <strong>${money(d.subtotal)}</strong>
        </div>`).join('')}</div>`;
}

function canalIcon(tipo) {
    if (tipo === 'DELIVERY') return '🛵';
    if (tipo === 'RECOJO') return '🛍️';
    return '🍽️';
}

/* CAJERO */
async function initCaja() {
    await verificarSesion(['CAJERO']);
    await cargarCaja();
    document.getElementById('btnActualizar')?.addEventListener('click', cargarCaja);
    document.getElementById('btnSalir')?.addEventListener('click', cerrarSesion);
    document.getElementById('btnConfirmarPago')?.addEventListener('click', async () => {
        if (!pedidoSeleccionado) return mostrarMensaje('Selecciona un pedido.', 'warning');
        try {
            const metodo = document.getElementById('metodoPagoDetalle').value || pedidoSeleccionado.metodoPago || 'EFECTIVO';
            await confirmarPago(pedidoSeleccionado.idPedido, metodo, pedidoSeleccionado.total);
            mostrarMensaje('Pago confirmado y boleta interna generada.', 'success');
            await cargarCaja();
        } catch (e) { mostrarMensaje(e.message, 'danger'); }
    });
    document.getElementById('btnRegularizar')?.addEventListener('click', async () => cambiarPagoCaja('POR_REGULARIZAR'));
    document.getElementById('btnAnularPago')?.addEventListener('click', async () => cambiarPagoCaja('ANULADO'));
}

async function cargarCaja() {
    datosPanel = await cargarPanel('cajero');
    const t = datosPanel.tarjetas || {};
    renderMetricas('metricasCaja', [
        {label:'Pendientes', value:t.pendientes || 0, icon:'⏱', sub:'Por confirmar'},
        {label:'Pagados', value:t.pagados || 0, icon:'✓', sub:'Con pago'},
        {label:'Por regularizar', value:t.regularizar || 0, icon:'▣', sub:'Revisar'},
        {label:'Anulados', value:t.anulados || 0, icon:'×', sub:'Cancelados'}
    ]);
    const tbody = document.getElementById('tablaCaja');
    tbody.innerHTML = (datosPanel.pedidos || []).map(p => `
        <tr data-id="${p.idPedido}">
            <td>PE-${String(p.idPedido).padStart(4,'0')}</td>
            <td>${canalIcon(p.tipoAtencion)} ${p.tipoAtencion}</td>
            <td>${escapeHtml(p.cliente || 'Cliente no registrado')}</td>
            <td>${money(p.total)}</td>
            <td>${badge(p.estado)}</td>
            <td>${badge(p.estadoPago)}</td>
            <td>${escapeHtml(p.metodoPago || '-')}</td>
            <td><button class="btn btn-sm btn-outline-danger" data-ver-caja="${p.idPedido}">Ver</button></td>
        </tr>`).join('') || '<tr><td colspan="8" class="text-center small-muted">No hay pedidos registrados.</td></tr>';
    document.querySelectorAll('[data-ver-caja]').forEach(btn => btn.addEventListener('click', () => seleccionarCaja(Number(btn.dataset.verCaja))));
    seleccionarCaja((datosPanel.pedidos || [])[0]?.idPedido);
}

function seleccionarCaja(idPedido) {
    if (!idPedido) return;
    pedidoSeleccionado = (datosPanel.pedidos || []).find(p => Number(p.idPedido) === Number(idPedido));
    if (!pedidoSeleccionado) return;
    document.querySelectorAll('#tablaCaja tr').forEach(tr => tr.classList.toggle('table-active', Number(tr.dataset.id) === Number(idPedido)));
    document.getElementById('detalleCaja').innerHTML = `
        <div class="d-flex justify-content-between align-items-start mb-2"><div><small>ID pedido</small><h4>PE-${String(pedidoSeleccionado.idPedido).padStart(4,'0')}</h4></div>${badge(pedidoSeleccionado.estadoPago)}</div>
        <p><b>Canal:</b> ${canalIcon(pedidoSeleccionado.tipoAtencion)} ${pedidoSeleccionado.tipoAtencion}</p>
        <p><b>Cliente:</b> ${escapeHtml(pedidoSeleccionado.cliente || '-')}</p>
        <p><b>Total:</b> ${money(pedidoSeleccionado.total)}</p>
        <p><b>Estado pedido:</b> ${badge(pedidoSeleccionado.estado)}</p>
        <p><b>Observación:</b> ${escapeHtml(pedidoSeleccionado.observacion || '-')}</p>
        <hr>${filasDetalles(pedidoSeleccionado.detalles)}
    `;
    const metodo = document.getElementById('metodoPagoDetalle');
    if (metodo) metodo.value = pedidoSeleccionado.metodoPago || 'EFECTIVO';
}

async function cambiarPagoCaja(estadoPago) {
    if (!pedidoSeleccionado) return mostrarMensaje('Selecciona un pedido.', 'warning');
    try {
        await actualizarEstadoPago(pedidoSeleccionado.idPedido, estadoPago);
        mostrarMensaje('Estado de pago actualizado.', 'success');
        await cargarCaja();
    } catch (e) { mostrarMensaje(e.message, 'danger'); }
}

/* COCINA */
async function initCocina() {
    await verificarSesion(['COCINA']);
    await cargarCocina();
    document.getElementById('btnActualizar')?.addEventListener('click', cargarCocina);
    document.getElementById('btnSalir')?.addEventListener('click', cerrarSesion);
    document.getElementById('btnIniciarPreparacion')?.addEventListener('click', async () => cambiarEstadoCocina('PREPARANDO'));
    document.getElementById('btnMarcarListo')?.addEventListener('click', async () => cambiarEstadoCocina('LISTO'));
}

async function cargarCocina() {
    datosPanel = await cargarPanel('cocina');
    const t = datosPanel.tarjetas || {};
    renderMetricas('metricasCocina', [
        {label:'Pendientes', value:t.pendientes || 0, icon:'⏰', sub:'Por preparar'},
        {label:'En preparación', value:t.preparando || 0, icon:'👨‍🍳', sub:'En cocina'},
        {label:'Listos', value:t.listos || 0, icon:'✓', sub:'Para entregar'},
        {label:'Prioridad actual', value:t.prioridad ? `#${t.prioridad}` : '-', icon:'⚑', sub:'Pedido más antiguo'}
    ]);
    const tbody = document.getElementById('tablaCocina');
    tbody.innerHTML = (datosPanel.pedidos || []).map((p, i) => `
        <tr data-id="${p.idPedido}">
            <td><span class="priority-badge">#${i + 1}</span></td>
            <td>PE-${String(p.idPedido).padStart(4,'0')}</td>
            <td>${canalIcon(p.tipoAtencion)} ${p.mesa || p.tipoAtencion}</td>
            <td>${s(p.hora,'-')}</td>
            <td>${(p.detalles || []).length} productos</td>
            <td>${escapeHtml(p.observacion || '-')}</td>
            <td>${badge(p.estado)}</td>
            <td><button class="btn btn-sm btn-outline-danger" data-ver-cocina="${p.idPedido}">Ver</button></td>
        </tr>`).join('') || '<tr><td colspan="8" class="text-center small-muted">No hay comandas pendientes.</td></tr>';
    document.querySelectorAll('[data-ver-cocina]').forEach(btn => btn.addEventListener('click', () => seleccionarCocina(Number(btn.dataset.verCocina))));
    seleccionarCocina((datosPanel.pedidos || [])[0]?.idPedido);
}

function seleccionarCocina(idPedido) {
    if (!idPedido) return;
    pedidoSeleccionado = (datosPanel.pedidos || []).find(p => Number(p.idPedido) === Number(idPedido));
    if (!pedidoSeleccionado) return;
    document.querySelectorAll('#tablaCocina tr').forEach(tr => tr.classList.toggle('table-active', Number(tr.dataset.id) === Number(idPedido)));
    document.getElementById('detalleCocina').innerHTML = `
        <div class="kitchen-alert">${pedidoSeleccionado.estado === 'PENDIENTE' ? 'Espera iniciar preparación' : 'Preparación en curso'}</div>
        <p><b>ID pedido:</b> PE-${String(pedidoSeleccionado.idPedido).padStart(4,'0')}</p>
        <p><b>Origen:</b> ${canalIcon(pedidoSeleccionado.tipoAtencion)} ${pedidoSeleccionado.mesa || pedidoSeleccionado.tipoAtencion}</p>
        <p><b>Hora:</b> ${s(pedidoSeleccionado.hora,'-')}</p>
        <p><b>Estado:</b> ${badge(pedidoSeleccionado.estado)}</p>
        <hr><h6>Productos solicitados</h6>${filasDetalles(pedidoSeleccionado.detalles)}
        <p class="mt-3"><b>Observación:</b> ${escapeHtml(pedidoSeleccionado.observacion || '-')}</p>
    `;
}

async function cambiarEstadoCocina(estado) {
    if (!pedidoSeleccionado) return mostrarMensaje('Selecciona una comanda.', 'warning');
    try {
        await actualizarEstadoPedido(pedidoSeleccionado.idPedido, estado);
        mostrarMensaje('Estado actualizado.', 'success');
        await cargarCocina();
    } catch (e) { mostrarMensaje(e.message, 'danger'); }
}

/* MESERO */
async function initMesero() {
    await verificarSesion(['MESERO']);
    await cargarMesero();
    document.getElementById('btnActualizar')?.addEventListener('click', cargarMesero);
    document.getElementById('btnSalir')?.addEventListener('click', cerrarSesion);
    document.getElementById('btnAgregarProductoMesa')?.addEventListener('click', agregarProductoMesa);
    document.getElementById('btnRegistrarPedidoMesa')?.addEventListener('click', registrarPedidoMesa);
}

async function cargarMesero() {
    datosPanel = await cargarPanel('mesero');
    productosMesero = datosPanel.productos || [];
    const t = datosPanel.tarjetas || {};
    renderMetricas('metricasMesero', [
        {label:'Mesas ocupadas', value:`${t.mesasOcupadas || 0} / ${t.totalMesas || 0}`, icon:'👥', sub:'Salón'},
        {label:'Pedidos registrados', value:t.pedidosMesa || 0, icon:'▤', sub:'Hoy'},
        {label:'En cocina', value:t.enCocina || 0, icon:'👨‍🍳', sub:'Pendientes'},
        {label:'Servidos', value:t.servidos || 0, icon:'🍽️', sub:'Entregados'}
    ]);
    renderMesas();
    renderSelectProductos();
    renderCarritoMesa();
    renderPedidosMesa();
}

function renderMesas() {
    const cont = document.getElementById('gridMesas');
    cont.innerHTML = (datosPanel.mesas || []).map(m => `
        <button class="mesa-card mesa-${m.estado}" data-mesa="${m.idMesa}">
            <strong>${escapeHtml(m.codigoMesa)}</strong><span>${m.capacidad} pers.</span><small>${m.estado}</small>
        </button>`).join('');
    document.querySelectorAll('[data-mesa]').forEach(btn => btn.addEventListener('click', () => {
        document.getElementById('mesaPedido').value = btn.dataset.mesa;
        document.querySelectorAll('[data-mesa]').forEach(b => b.classList.remove('selected'));
        btn.classList.add('selected');
    }));
}

function renderSelectProductos() {
    const select = document.getElementById('productoMesa');
    if (!select) return;
    select.innerHTML = '<option value="">Selecciona producto...</option>' + productosMesero.map(p => `<option value="${p.idProducto}">${escapeHtml(p.nombre)} - ${money(p.precio)}</option>`).join('');
    const mesa = document.getElementById('mesaPedido');
    mesa.innerHTML = '<option value="">Selecciona mesa...</option>' + (datosPanel.mesas || []).map(m => `<option value="${m.idMesa}">${escapeHtml(m.codigoMesa)} (${m.estado})</option>`).join('');
}

function agregarProductoMesa() {
    const idProducto = Number(document.getElementById('productoMesa').value);
    if (!idProducto) return mostrarMensaje('Selecciona un producto.', 'warning');
    const producto = productosMesero.find(p => Number(p.idProducto) === idProducto);
    const existente = carritoMesa.find(x => x.idProducto === idProducto);
    if (existente) existente.cantidad += 1;
    else carritoMesa.push({ idProducto, nombre: producto.nombre, cantidad: 1, precioUnitario: Number(producto.precio), subtotal: Number(producto.precio) });
    renderCarritoMesa();
}

function renderCarritoMesa() {
    const tbody = document.getElementById('tablaCarritoMesa');
    if (!tbody) return;
    carritoMesa.forEach(i => i.subtotal = Number(i.precioUnitario) * Number(i.cantidad));
    tbody.innerHTML = carritoMesa.map((i, idx) => `
        <tr>
            <td>${escapeHtml(i.nombre)}</td>
            <td><input type="number" min="1" class="form-control form-control-sm" value="${i.cantidad}" data-cantidad-mesa="${idx}"></td>
            <td>${money(i.precioUnitario)}</td>
            <td>${money(i.subtotal)}</td>
            <td><button class="btn btn-sm btn-outline-danger" data-quitar-mesa="${idx}">×</button></td>
        </tr>`).join('') || '<tr><td colspan="5" class="text-center small-muted">Agrega productos para registrar el pedido.</td></tr>';
    document.querySelectorAll('[data-cantidad-mesa]').forEach(inp => inp.addEventListener('input', () => { carritoMesa[Number(inp.dataset.cantidadMesa)].cantidad = Math.max(1, Number(inp.value || 1)); renderCarritoMesa(); }));
    document.querySelectorAll('[data-quitar-mesa]').forEach(btn => btn.addEventListener('click', () => { carritoMesa.splice(Number(btn.dataset.quitarMesa), 1); renderCarritoMesa(); }));
    document.getElementById('totalMesa').textContent = money(carritoMesa.reduce((a,b)=>a + b.subtotal, 0));
}

async function registrarPedidoMesa() {
    const idMesa = Number(document.getElementById('mesaPedido').value);
    if (!idMesa) return mostrarMensaje('Selecciona una mesa.', 'warning');
    if (!carritoMesa.length) return mostrarMensaje('Agrega productos al pedido.', 'warning');
    const total = carritoMesa.reduce((a,b)=>a + b.subtotal, 0);
    const detalles = carritoMesa.map(i => ({ idProducto: i.idProducto, cantidad: i.cantidad, precioUnitario: i.precioUnitario, subtotal: i.subtotal }));
    try {
        const data = await jsonFetch(`${API.pedido}?action=insertar`, {
            method: 'POST',
            headers: {'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8'},
            body: formBody({ idCliente: 0, idUsuario: sesionActual.idUsuario, idMesa, tipoAtencion: 'MESA', total, estado: 'PENDIENTE', estadoPago: 'PENDIENTE', observacionCliente: document.getElementById('observacionMesa').value, detalles: JSON.stringify(detalles) })
        });
        if (!data.success) throw new Error(data.message);
        await jsonFetch(`${API.panel}?action=actualizarMesa`, { method: 'POST', headers: {'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8'}, body: formBody({ idMesa, estado: 'OCUPADA' }) });
        carritoMesa = [];
        document.getElementById('observacionMesa').value = '';
        mostrarMensaje(`Pedido PE-${String(data.idPedido).padStart(4,'0')} registrado y enviado a cocina.`, 'success');
        await cargarMesero();
    } catch (e) { mostrarMensaje(e.message, 'danger'); }
}

function renderPedidosMesa() {
    const tbody = document.getElementById('tablaPedidosMesa');
    tbody.innerHTML = (datosPanel.pedidos || []).map(p => `
        <tr>
            <td>PE-${String(p.idPedido).padStart(4,'0')}</td>
            <td>${escapeHtml(p.mesa || '-')}</td>
            <td>${(p.detalles || []).length} productos</td>
            <td>${s(p.hora,'-')}</td>
            <td>${badge(p.estado)}</td>
            <td>
                <button class="btn btn-sm btn-outline-success" data-servir="${p.idPedido}">Servido</button>
                <button class="btn btn-sm btn-outline-danger" data-cancelar="${p.idPedido}">Cancelar</button>
            </td>
        </tr>`).join('') || '<tr><td colspan="6" class="text-center small-muted">No hay pedidos de mesa.</td></tr>';
    document.querySelectorAll('[data-servir]').forEach(btn => btn.addEventListener('click', async () => { await actualizarEstadoPedido(btn.dataset.servir, 'ENTREGADO'); mostrarMensaje('Pedido marcado como servido.', 'success'); await cargarMesero(); }));
    document.querySelectorAll('[data-cancelar]').forEach(btn => btn.addEventListener('click', async () => { await actualizarEstadoPedido(btn.dataset.cancelar, 'CANCELADO'); mostrarMensaje('Pedido cancelado.', 'success'); await cargarMesero(); }));
}

/* REPARTIDOR */
async function initRepartidor() {
    await verificarSesion(['REPARTIDOR']);
    await cargarRepartidor();
    document.getElementById('btnActualizar')?.addEventListener('click', cargarRepartidor);
    document.getElementById('btnSalir')?.addEventListener('click', cerrarSesion);
    document.getElementById('btnAceptarReparto')?.addEventListener('click', async () => cambiarEstadoRepartidor('EN_REPARTO'));
    document.getElementById('btnConfirmarEntrega')?.addEventListener('click', confirmarEntregaRepartidor);
    document.getElementById('btnConfirmarPagoDelivery')?.addEventListener('click', confirmarPagoRepartidor);
}

async function cargarRepartidor() {
    datosPanel = await cargarPanel('repartidor');
    const t = datosPanel.tarjetas || {};
    document.getElementById('repPendientes').textContent = t.pendientes || 0;
    document.getElementById('repCamino').textContent = t.enCamino || 0;
    document.getElementById('repEntregados').textContent = t.entregados || 0;
    const lista = document.getElementById('listaRepartos');
    lista.innerHTML = (datosPanel.pedidos || []).map(p => `
        <button class="delivery-item" data-reparto="${p.idPedido}">
            <b>#P-${String(p.idPedido).padStart(4,'0')}</b>
            <span>${escapeHtml(p.cliente || 'Cliente')}</span>
            <small>${escapeHtml(p.direccion || '-')}</small>
            ${badge(p.estado)}
        </button>`).join('') || '<p class="small-muted text-center my-3">No hay pedidos listos para reparto.</p>';
    document.querySelectorAll('[data-reparto]').forEach(btn => btn.addEventListener('click', () => seleccionarReparto(Number(btn.dataset.reparto))));
    seleccionarReparto((datosPanel.pedidos || [])[0]?.idPedido);
}

function seleccionarReparto(idPedido) {
    if (!idPedido) return;
    pedidoSeleccionado = (datosPanel.pedidos || []).find(p => Number(p.idPedido) === Number(idPedido));
    if (!pedidoSeleccionado) return;
    document.querySelectorAll('[data-reparto]').forEach(b => b.classList.toggle('active', Number(b.dataset.reparto) === Number(idPedido)));
    document.getElementById('detalleRepartidor').innerHTML = `
        <div class="d-flex justify-content-between align-items-start"><div><small>Pedido asignado</small><h3>#P-${String(pedidoSeleccionado.idPedido).padStart(4,'0')}</h3></div>${badge(pedidoSeleccionado.estado)}</div>
        <p><b>Cliente:</b> ${escapeHtml(pedidoSeleccionado.cliente || '-')}</p>
        <p><b>Teléfono:</b> ${escapeHtml(pedidoSeleccionado.telefono || '-')}</p>
        <p><b>Dirección:</b> ${escapeHtml(pedidoSeleccionado.direccion || '-')}</p>
        <p><b>Método de pago:</b> ${escapeHtml(pedidoSeleccionado.metodoPago || 'EFECTIVO')} · ${badge(pedidoSeleccionado.estadoPago)}</p>
        <hr>${filasDetalles(pedidoSeleccionado.detalles)}
        <h4 class="text-end mt-3">${money(pedidoSeleccionado.total)}</h4>
        <div class="d-grid gap-2 mt-3">
            <a class="btn btn-outline-danger" href="tel:${escapeHtml(pedidoSeleccionado.telefono || '')}">Llamar cliente</a>
            <a class="btn btn-outline-danger" target="_blank" href="https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(pedidoSeleccionado.direccion || '')}">Ver ubicación</a>
        </div>
    `;
    const sel = document.getElementById('metodoPagoRepartidor');
    if (sel) sel.value = pedidoSeleccionado.metodoPago || 'EFECTIVO';
}

async function cambiarEstadoRepartidor(estado) {
    if (!pedidoSeleccionado) return mostrarMensaje('Selecciona un delivery.', 'warning');
    try { await actualizarEstadoPedido(pedidoSeleccionado.idPedido, estado); mostrarMensaje('Reparto aceptado.', 'success'); await cargarRepartidor(); }
    catch (e) { mostrarMensaje(e.message, 'danger'); }
}

async function confirmarPagoRepartidor() {
    if (!pedidoSeleccionado) return mostrarMensaje('Selecciona un delivery.', 'warning');
    try {
        const metodo = document.getElementById('metodoPagoRepartidor').value || pedidoSeleccionado.metodoPago || 'EFECTIVO';
        await confirmarPago(pedidoSeleccionado.idPedido, metodo, pedidoSeleccionado.total);
        mostrarMensaje('Pago confirmado y boleta generada.', 'success');
        await cargarRepartidor();
    } catch (e) { mostrarMensaje(e.message, 'danger'); }
}

async function confirmarEntregaRepartidor() {
    if (!pedidoSeleccionado) return mostrarMensaje('Selecciona un delivery.', 'warning');
    if (pedidoSeleccionado.estadoPago !== 'PAGADO' && !confirm('Este pedido aún no figura como pagado. ¿Confirmar entrega de todos modos?')) return;
    try { await actualizarEstadoPedido(pedidoSeleccionado.idPedido, 'ENTREGADO'); mostrarMensaje('Entrega confirmada.', 'success'); await cargarRepartidor(); }
    catch (e) { mostrarMensaje(e.message, 'danger'); }
}

/* SISTEMAS */
async function initSistemas() {
    await verificarSesion(['SISTEMAS']);
    await cargarSistemas();
    document.getElementById('btnActualizar')?.addEventListener('click', cargarSistemas);
    document.getElementById('btnSalir')?.addEventListener('click', cerrarSesion);
}

async function cargarSistemas() {
    datosPanel = await cargarPanel('sistemas');
    const t = datosPanel.tarjetas || {};
    renderMetricas('metricasSistemas', [
        {label:'Estado del sistema', value:t.conexion || '-', icon:'✓', sub:'Conexión BD'},
        {label:'Pedidos registrados', value:t.pedidos || 0, icon:'▤', sub:'Total'},
        {label:'Pedidos en cocina', value:t.pedidosCocina || 0, icon:'👨‍🍳', sub:'Pendientes/activos'},
        {label:'Usuarios activos', value:t.usuariosActivos || 0, icon:'👤', sub:'Cuentas'},
        {label:'Productos activos', value:t.productosActivos || 0, icon:'🍜', sub:'Menú'},
        {label:'Reservas pendientes', value:t.reservasPendientes || 0, icon:'📅', sub:'Por confirmar'},
        {label:'Boletas emitidas', value:t.boletasEmitidas || 0, icon:'🧾', sub:'Comprobantes'},
        {label:'Pedidos cancelados', value:t.cancelados || 0, icon:'⚠', sub:'Revisar'}
    ]);
    document.getElementById('tablaProblemasSistema').innerHTML = (datosPanel.pedidosProblema || []).map(p => `
        <tr><td>PE-${String(p.idPedido).padStart(4,'0')}</td><td>${escapeHtml(p.cliente || '-')}</td><td>${p.tipoAtencion}</td><td>${badge(p.estado)}</td><td>${badge(p.estadoPago)}</td><td>${escapeHtml(p.observacion || '-')}</td></tr>`
    ).join('') || '<tr><td colspan="6" class="text-center small-muted">No hay pedidos problemáticos registrados.</td></tr>';
    document.getElementById('tablaImpresionSistema').innerHTML = (datosPanel.impresionCocina || []).map(p => `
        <tr><td>PE-${String(p.idPedido).padStart(4,'0')}</td><td>${s(p.hora,'-')}</td><td>${p.tipoAtencion}</td><td>${badge(p.estado)}</td><td>Registrado en BD</td></tr>`
    ).join('') || '<tr><td colspan="5" class="text-center small-muted">Sin comandas activas.</td></tr>';
    document.getElementById('tablaUsuariosSistema').innerHTML = (datosPanel.usuarios || []).map(u => `
        <tr><td>${escapeHtml(u.nombresCompletos)}</td><td>${escapeHtml(u.nombreUsuario)}</td><td>${u.rol}</td><td>${badge(u.estado)}</td></tr>`
    ).join('') || '<tr><td colspan="4" class="text-center small-muted">Sin usuarios registrados.</td></tr>';
}

window.addEventListener('DOMContentLoaded', () => {
    const init = { caja: initCaja, cocina: initCocina, mesero: initMesero, repartidor: initRepartidor, sistemas: initSistemas }[panelActual];
    if (init) init().catch(e => mostrarMensaje(e.message || 'Error al cargar panel', 'danger'));
});
