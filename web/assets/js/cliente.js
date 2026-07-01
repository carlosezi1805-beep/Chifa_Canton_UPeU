(() => {
  const API = {
    productos: 'ProductoController',
    clientes: 'ClienteController',
    pedidos: 'PedidoController',
    reservas: 'ReservaController'
  };

  const DELIVERY_FEE = 3.00;
  let products = [];
  let cart = loadCart();
  let currentView = 'inicio';
  let lastEstadoPedidoId = 0;
  let estadoAutoRefresh = null;

  const $ = (selector) => document.querySelector(selector);
  const $$ = (selector) => Array.from(document.querySelectorAll(selector));

  function money(value) {
    return `S/ ${Number(value || 0).toFixed(2)}`;
  }

  function normalizeText(value) {
    return String(value || '').trim().toLowerCase();
  }

  function loadCart() {
    try {
      return JSON.parse(localStorage.getItem('chifa_canton_cart') || '[]');
    } catch (e) {
      return [];
    }
  }

  function saveCart() {
    localStorage.setItem('chifa_canton_cart', JSON.stringify(cart));
  }

  function showToast(message) {
    const toastElement = $('#appToast');
    $('#toastText').textContent = message;
    bootstrap.Toast.getOrCreateInstance(toastElement, { delay: 2500 }).show();
  }

  function showError(boxId, message) {
    const box = $(boxId);
    box.textContent = message;
    box.classList.remove('d-none');
  }

  function hideError(boxId) {
    const box = $(boxId);
    if (box) box.classList.add('d-none');
  }

  function showView(view) {
    currentView = view || 'inicio';
    $$('.view').forEach(section => section.classList.remove('active'));
    const target = $(`#view-${currentView}`);
    if (target) target.classList.add('active');

    $$('[data-view-link]').forEach(link => {
      link.classList.toggle('active', link.dataset.viewLink === currentView);
    });

    const navbar = bootstrap.Collapse.getInstance($('#mainNavbar'));
    if (navbar) navbar.hide();
    const offcanvasElement = $('#cartOffcanvas');
    const offcanvas = bootstrap.Offcanvas.getInstance(offcanvasElement);
    if (offcanvas) offcanvas.hide();
    window.scrollTo({ top: 0, behavior: 'smooth' });
    renderCarts();
    if (currentView === 'estado') prepararVistaEstado();
  }

  function bindNavigation() {
    document.addEventListener('click', (event) => {
      const link = event.target.closest('[data-view-link]');
      if (!link) return;
      event.preventDefault();
      const view = link.dataset.viewLink;
      history.replaceState(null, '', `#${view}`);
      showView(view);
    });
  }

  async function getJson(url) {
    const response = await fetch(url, { headers: { 'Accept': 'application/json' } });
    if (!response.ok) throw new Error(`Error HTTP ${response.status}`);
    return response.json();
  }

  async function postForm(url, data) {
    const response = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: new URLSearchParams(data)
    });
    if (!response.ok) throw new Error(`Error HTTP ${response.status}`);
    return response.json();
  }

  function mapProduct(p) {
    const categoria = p.categoria || 'General';
    return {
      id: Number(p.idProducto || p.id || 0),
      nombre: p.nombre || 'Producto sin nombre',
      categoria,
      precio: Number(p.precio || 0),
      descripcion: p.descripcion || categoria,
      estado: String(p.estado || 'ACTIVO'),
      imagen: resolveProductImage(p.imagen)
    };
  }

  function resolveProductImage(imageName) {
    const cleanName = String(imageName || '').trim();
    if (!cleanName) return '';

    // 100% desde PRODUCTOS.IMAGEN.
    // Si la BD guarda una URL/ruta completa, se usa tal cual.
    // Si la BD guarda solo el nombre del archivo, se busca en assets/img/productos/.
    if (/^(https?:)?\/\//i.test(cleanName) || cleanName.startsWith('assets/')) {
      return cleanName;
    }

    return `assets/img/productos/${cleanName.replace(/^\/+/, '')}`;
  }

  async function loadProducts() {
    const status = $('#productsStatus');
    try {
      status.classList.remove('d-none');
      status.textContent = 'Cargando productos desde ProductoController...';
      const data = await getJson(`${API.productos}?action=listar`);
      products = data.map(mapProduct).filter(p => p.id && p.estado.toUpperCase() === 'ACTIVO');
      status.classList.add('d-none');
    } catch (error) {
      products = [];
      status.classList.remove('d-none');
      status.innerHTML = `<i class="bi bi-exclamation-triangle"></i> No se pudieron cargar productos. Verifica la conexión a Oracle y ProductoController.`;
    }
    renderCategoryOptions();
    renderProducts();
    renderFeatured();
  }

  function renderCategoryOptions() {
    const select = $('#categorySelect');
    const categories = Array.from(new Set(products.map(p => p.categoria))).sort();
    select.innerHTML = '<option value="todos">Todas las categorías</option>' +
      categories.map(c => `<option value="${escapeHtml(c)}">${escapeHtml(c)}</option>`).join('');
  }

  function renderFeatured() {
    const grid = $('#featuredGrid');
    const featured = products.slice(0, 4);
    if (!featured.length) {
      grid.innerHTML = `<div class="col-12"><div class="card-glass p-4 text-center text-soft">Los platos destacados aparecerán cuando el backend devuelva productos activos.</div></div>`;
      return;
    }
    grid.innerHTML = featured.map(p => productCardHtml(p, true)).join('');
    bindAddButtons(grid);
  }

  function renderProducts() {
    const grid = $('#productsGrid');
    if (!grid) return;
    const term = normalizeText($('#searchInput').value);
    const category = $('#categorySelect').value;
    let list = products;
    if (category !== 'todos') list = list.filter(p => p.categoria === category);
    if (term) list = list.filter(p => normalizeText(`${p.nombre} ${p.descripcion} ${p.categoria}`).includes(term));

    if (!list.length) {
      grid.innerHTML = `<div class="col-12"><div class="card-glass p-5 text-center text-soft"><i class="bi bi-search fs-1 d-block mb-3"></i>No hay productos para mostrar.</div></div>`;
      return;
    }

    grid.innerHTML = list.map(p => productCardHtml(p, false)).join('');
    bindAddButtons(grid);
  }

  function productCardHtml(p, featured) {
    return `
      <div class="col-sm-6 ${featured ? 'col-lg-3' : 'col-xl-4'}">
        <article class="product-card">
          <div class="product-img" style="background-image:url('${p.imagen}')"></div>
          <div class="product-body">
            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
              <span class="category-badge">${escapeHtml(p.categoria)}</span>
              <span class="product-price">${money(p.precio)}</span>
            </div>
            <h3 class="product-title">${escapeHtml(p.nombre)}</h3>
            <p class="product-desc">${escapeHtml(p.descripcion)}</p>
            <button class="btn btn-chifa w-100" data-add-product="${p.id}">
              <i class="bi bi-plus-circle"></i> Agregar
            </button>
          </div>
        </article>
      </div>`;
  }

  function bindAddButtons(scope) {
    scope.querySelectorAll('[data-add-product]').forEach(button => {
      button.addEventListener('click', () => addToCart(Number(button.dataset.addProduct)));
    });
  }

  function addToCart(productId) {
    const product = products.find(p => p.id === productId);
    if (!product) return;
    const existing = cart.find(item => item.id === productId);
    if (existing) {
      existing.cantidad += 1;
    } else {
      cart.push({ ...product, cantidad: 1 });
    }
    saveCart();
    renderCarts();
    showToast(`${product.nombre} agregado al carrito`);
  }

  function changeQty(productId, delta) {
    const item = cart.find(i => i.id === productId);
    if (!item) return;
    item.cantidad += delta;
    if (item.cantidad <= 0) cart = cart.filter(i => i.id !== productId);
    saveCart();
    renderCarts();
  }

  function cartTotals() {
    const subtotal = cart.reduce((acc, item) => acc + item.precio * item.cantidad, 0);
    const delivery = $('#tipoAtencion') && $('#tipoAtencion').value === 'DELIVERY' ? DELIVERY_FEE : 0;
    return { subtotal, delivery, total: subtotal + delivery };
  }

  function renderCarts() {
    $('#cartCount').textContent = cart.reduce((acc, item) => acc + item.cantidad, 0);
    renderCartInto('#cartMini', true);
    renderCartInto('#cartOffcanvasBody', true);
    renderCartInto('#checkoutCart', false);
  }

  function renderCartInto(selector, showCheckoutButton) {
    const box = $(selector);
    if (!box) return;
    if (!cart.length) {
      box.innerHTML = `<div class="cart-empty"><i class="bi bi-bag-x fs-1 d-block mb-2"></i>Tu carrito está vacío.</div>`;
      return;
    }
    const { subtotal, delivery, total } = cartTotals();
    box.innerHTML = `
      <div class="cart-list">
        ${cart.map(item => `
          <div class="cart-item">
            <div>
              <div class="cart-item-title">${escapeHtml(item.nombre)}</div>
              <div class="cart-item-meta">${money(item.precio)} c/u · ${escapeHtml(item.categoria)}</div>
              <div class="qty-control mt-2">
                <button type="button" data-qty="-1" data-id="${item.id}">−</button>
                <strong>${item.cantidad}</strong>
                <button type="button" data-qty="1" data-id="${item.id}">+</button>
              </div>
            </div>
            <strong>${money(item.precio * item.cantidad)}</strong>
          </div>`).join('')}
      </div>
      <div class="pt-3">
        <div class="cart-total-line"><span>Subtotal</span><span>${money(subtotal)}</span></div>
        <div class="cart-total-line"><span>Delivery</span><span>${money(delivery)}</span></div>
        <div class="cart-total-line total"><span>Total</span><span>${money(total)}</span></div>
        ${showCheckoutButton ? `<button type="button" class="btn btn-chifa w-100 mt-3" data-view-link="checkout"><i class="bi bi-arrow-right-circle"></i> Finalizar pedido</button>` : ''}
      </div>`;

    box.querySelectorAll('[data-qty]').forEach(button => {
      button.addEventListener('click', () => changeQty(Number(button.dataset.id), Number(button.dataset.qty)));
    });
  }

  function updatePaymentAndDeliveryFields() {
    const esDelivery = $('#tipoAtencion').value === 'DELIVERY';
    $('#direccionBox').classList.toggle('d-none', !esDelivery);

    // El método de pago debe verse SIEMPRE.
    // En delivery queda como dato referencial para que el repartidor sepa si debe llevar POS/cambio.
    $('#metodoPagoBox').classList.remove('d-none');

    renderCarts();
  }

  function bindFilters() {
    $('#searchInput').addEventListener('input', renderProducts);
    $('#categorySelect').addEventListener('change', renderProducts);
    $('#tipoAtencion').addEventListener('change', updatePaymentAndDeliveryFields);
  }

  async function obtenerCliente(datos) {
    const payload = {
      action: 'insertar',
      idCliente: '0',
      tipoDocumento: datos.tipoDocumento,
      numeroDocumento: datos.numeroDocumento,
      nombresCompletos: datos.nombresCompletos,
      email: datos.email || '',
      telefono: datos.telefono,
      direccion: datos.direccion || '',
      requiereDireccion: datos.requiereDireccion ? 'true' : 'false'
    };

    const respuesta = await postForm(API.clientes, payload);
    if (respuesta.success && respuesta.idCliente) return Number(respuesta.idCliente);

    const existente = await buscarClienteExistente(datos.tipoDocumento, datos.numeroDocumento);
    if (existente) {
      await actualizarClienteExistente(existente, datos);
      return Number(existente.idCliente);
    }

    throw new Error(respuesta.message || 'No se pudo registrar ni encontrar al cliente.');
  }

  async function actualizarClienteExistente(existente, datos) {
    const direccionNueva = (datos.direccion || '').trim();
    const emailNuevo = (datos.email || '').trim();
    const telefonoNuevo = (datos.telefono || '').trim();

    const payload = {
      action: 'actualizar',
      idCliente: String(existente.idCliente),
      tipoDocumento: existente.tipoDocumento || datos.tipoDocumento,
      numeroDocumento: existente.numeroDocumento || datos.numeroDocumento,
      nombresCompletos: datos.nombresCompletos || existente.nombresCompletos || '',
      email: emailNuevo || existente.email || '',
      telefono: telefonoNuevo || existente.telefono || '',
      direccion: direccionNueva || existente.direccion || '',
      requiereDireccion: datos.requiereDireccion ? 'true' : 'false'
    };

    await postForm(API.clientes, payload);
  }

  async function buscarClienteExistente(tipoDocumento, numeroDocumento) {
    try {
      const clientes = await getJson(`${API.clientes}?action=listar`);
      return clientes.find(c => c.tipoDocumento === tipoDocumento && c.numeroDocumento === numeroDocumento);
    } catch (error) {
      return null;
    }
  }

  function getSelectedText(selector) {
    const select = $(selector);
    if (!select || !select.selectedOptions || !select.selectedOptions.length) return '';
    return select.selectedOptions[0].textContent || '';
  }

  function normalizarDocumento(valor) {
    return String(valor || '')
      .trim()
      .toUpperCase()
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '');
  }

  function obtenerTipoDocumento(selectSelector) {
    const select = $(selectSelector);
    const value = select ? select.value : '';
    const texto = getSelectedText(selectSelector);
    return normalizarDocumento(value || texto);
  }

  function validarNumeroDocumento(tipoDocumento, numeroDocumento) {
    const tipo = normalizarDocumento(tipoDocumento);
    const numero = String(numeroDocumento || '').trim().toUpperCase();

    if (tipo === 'DNI') {
      if (numero === '') throw new Error('Ingresa tu número de DNI.');
      if (!/^\d{8}$/.test(numero)) throw new Error('El DNI debe tener exactamente 8 números.');
      return;
    }

    if (tipo === 'RUC') {
      if (numero === '') throw new Error('Ingresa tu número de RUC.');
      if (!/^\d{11}$/.test(numero)) throw new Error('El RUC debe tener exactamente 11 números.');
      return;
    }

    if (tipo === 'CARNET') {
      if (numero === '') throw new Error('Ingresa tu número de carnet.');
      if (!/^[A-Z0-9]{9}$/.test(numero)) {
        throw new Error('El carnet debe tener exactamente 9 caracteres, solo letras y números.');
      }
      return;
    }

    if (tipo === 'PASAPORTE') {
      if (numero === '') throw new Error('Ingresa tu número de pasaporte.');
      if (!/^[A-Z0-9]{6,12}$/.test(numero)) {
        throw new Error('El pasaporte debe tener entre 6 y 12 caracteres, solo letras y números.');
      }
      return;
    }

    throw new Error('Selecciona un tipo de documento válido.');
  }

  function aplicarReglaInputDocumento(selectSelector, inputSelector) {
    const input = $(inputSelector);
    if (!input) return;

    const tipo = obtenerTipoDocumento(selectSelector);
    let valor = input.value || '';

    if (tipo === 'DNI') {
      input.maxLength = 8;
      input.inputMode = 'numeric';
      input.placeholder = '8 números';
      input.value = valor.replace(/\D/g, '').slice(0, 8);
      return;
    }

    if (tipo === 'RUC') {
      input.maxLength = 11;
      input.inputMode = 'numeric';
      input.placeholder = '11 números';
      input.value = valor.replace(/\D/g, '').slice(0, 11);
      return;
    }

    if (tipo === 'CARNET') {
      input.maxLength = 9;
      input.inputMode = 'text';
      input.placeholder = '9 letras o números';
      input.value = valor.replace(/[^a-zA-Z0-9]/g, '').slice(0, 9).toUpperCase();
      return;
    }

    if (tipo === 'PASAPORTE') {
      input.maxLength = 12;
      input.inputMode = 'text';
      input.placeholder = '6 a 12 letras o números';
      input.value = valor.replace(/[^a-zA-Z0-9]/g, '').slice(0, 12).toUpperCase();
      return;
    }

    input.removeAttribute('maxLength');
    input.inputMode = 'text';
  }

  function bindDocumentFields() {
    const pares = [
      ['#clienteTipoDoc', '#clienteDocumento'],
      ['#reservaTipoDoc', '#reservaDocumento']
    ];

    pares.forEach(([selectSelector, inputSelector]) => {
      const select = $(selectSelector);
      const input = $(inputSelector);

      if (!select || !input) return;

      select.addEventListener('change', () => aplicarReglaInputDocumento(selectSelector, inputSelector));
      input.addEventListener('input', () => aplicarReglaInputDocumento(selectSelector, inputSelector));

      aplicarReglaInputDocumento(selectSelector, inputSelector);
    });
  }

  function obtenerReglaTelefono(prefix) {
    const select = $(`#${prefix}CodigoTelefono`);
    if (!select) {
      return { codigo: '+51', digits: 9, min: 9, max: 9 };
    }

    const option = select.selectedOptions && select.selectedOptions.length ? select.selectedOptions[0] : null;
    const codigo = select.value || '+51';
    const digits = option && option.dataset.digits ? Number(option.dataset.digits) : null;
    const min = option && option.dataset.min ? Number(option.dataset.min) : digits;
    const max = option && option.dataset.max ? Number(option.dataset.max) : digits;

    return {
      codigo,
      digits,
      min: min || 6,
      max: max || 15
    };
  }

  function aplicarReglaTelefono(prefix) {
    const input = $(`#${prefix}Telefono`);
    if (!input) return;

    const regla = obtenerReglaTelefono(prefix);
    input.inputMode = 'numeric';
    input.maxLength = regla.max;
    input.value = String(input.value || '').replace(/\D/g, '').slice(0, regla.max);

    if (regla.digits) {
      input.placeholder = `${regla.digits} dígitos`;
    } else {
      input.placeholder = `${regla.min} a ${regla.max} dígitos`;
    }
  }

  function validarTelefono(prefix) {
    aplicarReglaTelefono(prefix);

    const input = $(`#${prefix}Telefono`);
    const regla = obtenerReglaTelefono(prefix);
    const numero = input ? String(input.value || '').replace(/\D/g, '') : '';

    if (numero === '') {
      throw new Error('Ingresa el número de teléfono.');
    }

    if (regla.digits && numero.length !== regla.digits) {
      throw new Error(`El teléfono seleccionado debe tener exactamente ${regla.digits} dígitos.`);
    }

    if (!regla.digits && (numero.length < regla.min || numero.length > regla.max)) {
      throw new Error(`El teléfono seleccionado debe tener entre ${regla.min} y ${regla.max} dígitos.`);
    }

    return `${regla.codigo} ${numero}`;
  }

  function obtenerTelefonoCompleto(prefix) {
    return validarTelefono(prefix);
  }

  function bindPhoneFields() {
    ['cliente', 'reserva'].forEach(prefix => {
      const select = $(`#${prefix}CodigoTelefono`);
      const input = $(`#${prefix}Telefono`);

      if (!select || !input) return;

      select.addEventListener('change', () => aplicarReglaTelefono(prefix));
      input.addEventListener('input', () => aplicarReglaTelefono(prefix));
      aplicarReglaTelefono(prefix);
    });
  }

  function validateCheckout() {
    hideError('#checkoutError');

    if (!cart.length) {
      throw new Error('Agrega al menos un producto al carrito.');
    }

    const tipoAtencion = ($('#tipoAtencion').value || '').trim().toUpperCase();
    const tipoDocumento = obtenerTipoDocumento('#clienteTipoDoc');
    const numeroDocumento = $('#clienteDocumento') ? $('#clienteDocumento').value.trim() : '';
    const direccion = $('#clienteDireccion') ? $('#clienteDireccion').value.trim() : '';

    validarNumeroDocumento(tipoDocumento, numeroDocumento);
    validarTelefono('cliente');

    if (tipoAtencion === 'DELIVERY' && direccion === '') {
      throw new Error('Ingresa la dirección para delivery.');
    }

    const required = [
      ['#clienteNombres', 'Ingresa tus nombres.'],
      ['#clienteApellidos', 'Ingresa tus apellidos.']
    ];

    for (const [selector, message] of required) {
      const input = $(selector);
      if (!input || !input.value.trim()) {
        throw new Error(message);
      }
    }
  }

  async function registrarPedido(event) {
    event.preventDefault();
    try {
      validateCheckout();
      const button = $('#btnFinalizarPedido');
      button.disabled = true;
      button.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Registrando...';

      const tipoAtencion = ($('#tipoAtencion').value || 'DELIVERY').trim().toUpperCase();
      const metodoPago = ($('#metodoPago').value || 'EFECTIVO').trim().toUpperCase();
      const telefonoCompleto = obtenerTelefonoCompleto('cliente');
      const direccion = tipoAtencion === 'DELIVERY' ? $('#clienteDireccion').value.trim() : '';
      const observacionBase = $('#observacionPedido').value.trim();
      const { subtotal, delivery, total } = cartTotals();
      const nombresCompletos = `${$('#clienteNombres').value.trim()} ${$('#clienteApellidos').value.trim()}`.trim();

      const idCliente = await obtenerCliente({
        tipoDocumento: $('#clienteTipoDoc').value,
        numeroDocumento: $('#clienteDocumento').value.trim(),
        nombresCompletos,
        email: $('#clienteEmail').value.trim(),
        telefono: telefonoCompleto,
        direccion,
        requiereDireccion: tipoAtencion === 'DELIVERY'
      });

      const detalles = cart.map(item => ({
        idProducto: item.id,
        cantidad: item.cantidad,
        precioUnitario: Number(item.precio.toFixed(2)),
        subtotal: Number((item.precio * item.cantidad).toFixed(2))
      }));

      const observacion = observacionBase || '';

      const respuesta = await postForm(API.pedidos, {
        action: 'insertar',
        idPedido: '0',
        idCliente: String(idCliente),
        idUsuario: '',
        idMesa: '',
        tipoAtencion,
        total: total.toFixed(2),
        estado: 'PENDIENTE',
        estadoPago: tipoAtencion === 'RECOJO' ? 'PAGADO' : 'PENDIENTE',
        observacionCliente: observacion,
        direccionDelivery: direccion,
        metodoPago: metodoPago,
        montoRecibido: tipoAtencion === 'RECOJO' ? total.toFixed(2) : '',
        idReserva: '',
        detalles: JSON.stringify(detalles)
      });

      if (!respuesta.success) throw new Error(respuesta.message || 'No se pudo registrar el pedido.');

      const idPedidoGenerado = Number(respuesta.idPedido || 0);
      const pedidoSnapshot = {
        idPedido: idPedidoGenerado,
        cliente: nombresCompletos,
        telefono: telefonoCompleto,
        tipoDocumento: $('#clienteTipoDoc').value,
        numeroDocumento: $('#clienteDocumento').value.trim(),
        tipoAtencion,
        metodoPago,
        direccion,
        observacion,
        items: cart.map(item => ({
          id: item.id,
          nombre: item.nombre,
          precio: item.precio,
          cantidad: item.cantidad,
          imagen: item.imagen
        })),
        subtotal,
        delivery,
        total,
        fecha: new Date().toISOString()
      };
      guardarUltimoPedido(pedidoSnapshot);

      const mensajeConfirmacion = tipoAtencion === 'RECOJO'
        ? 'Tu pedido de recojo fue registrado y se generó una boleta interna simple del sistema.'
        : 'Tu pedido delivery fue registrado. El personal del restaurante confirmará el pago antes de la entrega.';

      const filaPago = tipoAtencion === 'RECOJO'
        ? `<div class="cart-total-line"><span>Método de pago</span><strong>${metodoPago}</strong></div>`
        : `<div class="cart-total-line"><span>Método de pago referencial</span><strong>${metodoPago}</strong></div>
           <div class="cart-total-line"><span>Estado de pago</span><strong>PENDIENTE</strong></div>`;

      renderConfirmation({
        title: '¡Pedido registrado!',
        message: mensajeConfirmacion,
        html: `
          <div class="cart-total-line"><span>N° pedido</span><strong>${respuesta.idPedido || 'Generado'}</strong></div>
          <div class="cart-total-line"><span>Cliente</span><strong>${escapeHtml(nombresCompletos)}</strong></div>
          <div class="cart-total-line"><span>Tipo de atención</span><strong>${tipoAtencion}</strong></div>
          ${filaPago}
          <div class="cart-total-line"><span>Boleta interna</span><strong>${respuesta.boletaGenerada ? 'Generada' : 'Pendiente'}</strong></div>
          <div class="cart-total-line"><span>Subtotal</span><strong>${money(subtotal)}</strong></div>
          <div class="cart-total-line"><span>Delivery</span><strong>${money(delivery)}</strong></div>
          <div class="cart-total-line total"><span>Total</span><strong>${money(total)}</strong></div>`,
        statusOrderId: idPedidoGenerado
      });

      cart = [];
      saveCart();
      renderCarts();
      event.target.reset();
      $('#tipoAtencion').value = 'DELIVERY';
      updatePaymentAndDeliveryFields();
      showView('confirmacion');
    } catch (error) {
      showError('#checkoutError', error.message);
    } finally {
      const button = $('#btnFinalizarPedido');
      button.disabled = false;
      button.innerHTML = '<i class="bi bi-check-circle"></i> Registrar pedido';
    }
  }

  function validateReserva() {
    hideError('#reserveError');

    const tipoDocumento = obtenerTipoDocumento('#reservaTipoDoc');
    const numeroDocumento = $('#reservaDocumento') ? $('#reservaDocumento').value.trim() : '';

    validarNumeroDocumento(tipoDocumento, numeroDocumento);
    validarTelefono('reserva');

    const required = [
      ['#reservaNombre', 'Ingresa el nombre completo.'],
      ['#reservaFecha', 'Selecciona la fecha de reserva.'],
      ['#reservaHora', 'Selecciona la hora de reserva.'],
      ['#reservaPersonas', 'Selecciona la cantidad de personas.']
    ];

    for (const [selector, message] of required) {
      const input = $(selector);
      if (!input || !input.value.trim()) {
        throw new Error(message);
      }
    }

    const today = new Date().toISOString().slice(0, 10);
    if ($('#reservaFecha').value < today) {
      throw new Error('La fecha de reserva no puede ser anterior a hoy.');
    }
  }

  async function registrarReserva(event) {
    event.preventDefault();
    try {
      validateReserva();
      const button = $('#btnReservar');
      button.disabled = true;
      button.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Registrando...';

      const nombre = $('#reservaNombre').value.trim();
      const telefonoCompleto = obtenerTelefonoCompleto('reserva');
      const idCliente = await obtenerCliente({
        tipoDocumento: $('#reservaTipoDoc').value,
        numeroDocumento: $('#reservaDocumento').value.trim(),
        nombresCompletos: nombre,
        email: $('#reservaEmail').value.trim(),
        telefono: telefonoCompleto,
        direccion: '',
        requiereDireccion: false
      });

      const respuesta = await postForm(API.reservas, {
        action: 'insertar',
        idReserva: '0',
        idCliente: String(idCliente),
        idMesa: '',
        fechaReserva: $('#reservaFecha').value,
        horaReserva: $('#reservaHora').value,
        cantidadPersonas: $('#reservaPersonas').value,
        estado: 'PENDIENTE'
      });

      if (!respuesta.success) throw new Error(respuesta.message || 'No se pudo registrar la reserva.');

      renderConfirmation({
        title: '¡Reserva solicitada!',
        message: 'Tu solicitud quedó pendiente. Recepción revisará disponibilidad y confirmará la mesa.',
        html: `
          <div class="cart-total-line"><span>N° reserva</span><strong>${respuesta.idReserva || 'Generada'}</strong></div>
          <div class="cart-total-line"><span>Cliente</span><strong>${escapeHtml(nombre)}</strong></div>
          <div class="cart-total-line"><span>Fecha</span><strong>${$('#reservaFecha').value}</strong></div>
          <div class="cart-total-line"><span>Hora</span><strong>${$('#reservaHora').value}</strong></div>
          <div class="cart-total-line"><span>Personas</span><strong>${$('#reservaPersonas').value}</strong></div>
          <div class="cart-total-line total"><span>Estado</span><strong>PENDIENTE</strong></div>`
      });

      event.target.reset();
      setReservaMinDate();
      showView('confirmacion');
    } catch (error) {
      showError('#reserveError', error.message);
    } finally {
      const button = $('#btnReservar');
      button.disabled = false;
      button.innerHTML = '<i class="bi bi-calendar2-check"></i> Registrar reserva';
    }
  }

  function renderConfirmation({ title, message, html, statusOrderId }) {
    $('#confirmTitle').textContent = title;
    $('#confirmMessage').textContent = message;
    $('#confirmSummary').innerHTML = html;

    const btnEstado = $('#btnVerEstadoPedido');
    if (btnEstado && statusOrderId) {
      btnEstado.dataset.idPedido = String(statusOrderId);
      btnEstado.classList.remove('d-none');
    } else if (btnEstado) {
      btnEstado.dataset.idPedido = '';
      btnEstado.classList.add('d-none');
    }
  }

  function guardarUltimoPedido(snapshot) {
    if (!snapshot || !snapshot.idPedido) return;

    // Se usa sessionStorage para que el seguimiento sea del pedido reciente de esta pestaña,
    // no una búsqueda pública por cualquier ID de pedido.
    sessionStorage.setItem('chifa_canton_last_order', JSON.stringify(snapshot));
  }

  function cargarUltimoPedido() {
    try {
      return JSON.parse(sessionStorage.getItem('chifa_canton_last_order') || 'null');
    } catch (e) {
      return null;
    }
  }

  function mostrarEstadoSinPedido() {
    lastEstadoPedidoId = 0;
    const input = $('#estadoPedidoId');
    if (input) input.value = '';
    $('#estadoPanel').innerHTML = `
      <div class="text-center text-soft py-5">
        <i class="bi bi-shield-lock fs-1 d-block mb-3 text-warning"></i>
        <h4 class="text-white">No hay un pedido reciente para consultar</h4>
        <p class="mb-0">Por seguridad, esta pantalla solo muestra el pedido que acabas de registrar desde este navegador.</p>
      </div>`;
  }

  function prepararVistaEstado() {
    const ultimo = cargarUltimoPedido();
    if (ultimo && ultimo.idPedido) {
      const input = $('#estadoPedidoId');
      if (input) input.value = ultimo.idPedido;
      consultarEstadoPedido(false);
      return;
    }
    mostrarEstadoSinPedido();
  }

  function abrirEstadoPedido(idPedido) {
    const ultimo = cargarUltimoPedido();
    const id = Number(idPedido || ultimo?.idPedido || 0);

    if (!ultimo || !ultimo.idPedido || Number(ultimo.idPedido) !== id) {
      showView('estado');
      mostrarEstadoSinPedido();
      return;
    }

    lastEstadoPedidoId = id;
    const input = $('#estadoPedidoId');
    if (input) input.value = id;
    history.replaceState(null, '', '#estado');
    showView('estado');
    consultarEstadoPedido(true);
  }

  async function consultarEstadoPedido(mostrarCarga = true) {
    const snapshot = cargarUltimoPedido();
    const id = Number(snapshot?.idPedido || 0);

    if (!snapshot || !id) {
      hideError('#estadoError');
      mostrarEstadoSinPedido();
      return;
    }

    hideError('#estadoError');
    lastEstadoPedidoId = id;
    const input = $('#estadoPedidoId');
    if (input) input.value = id;

    if (mostrarCarga) {
      $('#estadoPanel').innerHTML = `<div class="text-center text-soft py-5"><span class="spinner-border text-warning"></span><div class="mt-3">Consultando estado de tu pedido...</div></div>`;
    }

    try {
      const params = new URLSearchParams({
        action: 'buscarPropio',
        idPedido: String(id),
        telefono: snapshot.telefono || '',
        numeroDocumento: snapshot.numeroDocumento || ''
      });

      const respuesta = await getJson(`${API.pedidos}?${params.toString()}`);
      if (!respuesta.success || !respuesta.data) {
        throw new Error(respuesta.message || 'No se pudo validar que este pedido pertenezca a tu sesión de compra.');
      }
      renderEstadoPedido(respuesta.data, snapshot);
      iniciarAutoRefreshEstado();
    } catch (error) {
      showError('#estadoError', error.message);
      renderEstadoPedido({
        idPedido: snapshot.idPedido,
        tipoAtencion: snapshot.tipoAtencion,
        total: snapshot.total,
        estado: 'PENDIENTE',
        estadoPago: snapshot.tipoAtencion === 'RECOJO' ? 'PAGADO' : 'PENDIENTE',
        observacion: snapshot.metodoPago ? `Pago referencial: ${snapshot.metodoPago}${snapshot.observacion ? ' | ' + snapshot.observacion : ''}` : snapshot.observacion
      }, snapshot);
    }
  }

  function iniciarAutoRefreshEstado() {
    if (estadoAutoRefresh) clearInterval(estadoAutoRefresh);
    estadoAutoRefresh = setInterval(() => {
      if (currentView === 'estado' && lastEstadoPedidoId) {
        consultarEstadoPedido(false);
      }
    }, 25000);
  }

  function obtenerPagoYObservacion(observacion) {
    const texto = String(observacion || '').trim();
    const resultado = { metodo: '', direccion: '', observacion: texto };
    const prefijo = 'pago referencial:';
    if (!texto.toLowerCase().startsWith(prefijo)) return resultado;

    const resto = texto.substring(prefijo.length).trim();
    const partes = resto.split('|').map(p => p.trim()).filter(Boolean);
    resultado.metodo = (partes.shift() || '').trim().toUpperCase();

    const obsLimpias = [];
    partes.forEach(parte => {
      const lower = parte.toLowerCase();
      if (lower.startsWith('dirección:') || lower.startsWith('direccion:')) {
        resultado.direccion = parte.substring(parte.indexOf(':') + 1).trim();
      } else if (lower.startsWith('cargo delivery')) {
        return;
      } else {
        obsLimpias.push(parte);
      }
    });

    resultado.observacion = obsLimpias.join(' | ').trim();
    return resultado;
  }

  function estadoIndice(estado, tipoAtencion) {
    const e = String(estado || 'PENDIENTE').toUpperCase();
    const delivery = String(tipoAtencion || '').toUpperCase() === 'DELIVERY';
    if (e === 'CANCELADO') return -1;
    if (e === 'PENDIENTE' || e === 'REGISTRADO') return 0;
    if (e === 'PREPARANDO' || e === 'EN_PREPARACION' || e === 'EN_COCINA') return 1;
    if (e === 'LISTO' || e === 'LISTO_PARA_ENTREGAR' || e === 'LISTO_PARA_RECOGER') return 2;
    if (e === 'EN_REPARTO' || e === 'EN_CAMINO' || e === 'REPARTO') return delivery ? 3 : 2;
    if (e === 'ENTREGADO' || e === 'ATENDIDO') return delivery ? 4 : 3;
    return 0;
  }

  function pasosPedido(tipoAtencion) {
    const delivery = String(tipoAtencion || '').toUpperCase() === 'DELIVERY';
    const pasos = [
      { titulo: 'Pedido recibido', icono: 'bi-receipt-cutoff', detalle: 'Tu pedido fue registrado.' },
      { titulo: 'En cocina', icono: 'bi-fire', detalle: 'El equipo está preparando tu pedido.' },
      { titulo: delivery ? 'Listo para entregar' : 'Listo para recoger', icono: 'bi-bag-check', detalle: delivery ? 'Recepción lo entregará al repartidor.' : 'Puedes acercarte a tienda.' }
    ];
    if (delivery) pasos.push({ titulo: 'En camino', icono: 'bi-truck', detalle: 'El repartidor va hacia tu dirección.' });
    pasos.push({ titulo: 'Entregado', icono: 'bi-check2-circle', detalle: 'El pedido fue entregado.' });
    return pasos;
  }

  function textoEstado(estado, tipoAtencion) {
    const e = String(estado || 'PENDIENTE').toUpperCase();
    if (e === 'CANCELADO') return 'Pedido cancelado';
    if (e === 'PENDIENTE' || e === 'REGISTRADO') return 'Pedido recibido';
    if (e === 'PREPARANDO' || e === 'EN_COCINA') return 'En cocina';
    if (e === 'LISTO' || e === 'LISTO_PARA_ENTREGAR' || e === 'LISTO_PARA_RECOGER') return String(tipoAtencion).toUpperCase() === 'DELIVERY' ? 'Listo para entregar' : 'Listo para recoger';
    if (e === 'EN_REPARTO' || e === 'EN_CAMINO') return 'En camino';
    if (e === 'ENTREGADO') return 'Entregado';
    return e.replaceAll('_', ' ');
  }

  function renderEstadoPedido(pedido, snapshot) {
    const local = snapshot && Number(snapshot.idPedido) === Number(pedido.idPedido) ? snapshot : null;
    const tipo = String(pedido.tipoAtencion || local?.tipoAtencion || 'DELIVERY').toUpperCase();
    const estado = String(pedido.estado || 'PENDIENTE').toUpperCase();
    const estadoPago = String(pedido.estadoPago || 'PENDIENTE').toUpperCase();
    const pagoObs = obtenerPagoYObservacion(pedido.observacion || '');
    const metodoPago = pagoObs.metodo || local?.metodoPago || 'POR CONFIRMAR';
    const observacionLimpia = pagoObs.observacion || local?.observacion || '';
    const direccion = local?.direccion || pagoObs.direccion || 'Se mostrará al personal de atención.';
    const pasos = pasosPedido(tipo);
    const activo = estadoIndice(estado, tipo);
    const cancelado = activo === -1;
    const total = pedido.total || local?.total || 0;
    const items = local?.items || [];

    $('#estadoPanel').innerHTML = `
      <div class="d-flex flex-column flex-md-row justify-content-between gap-3 align-items-md-start mb-4">
        <div>
          <span class="eyebrow"><i class="bi bi-dash-lg"></i> PEDIDO #${escapeHtml(pedido.idPedido)}</span>
          <h2 class="status-title mt-2 mb-1">${escapeHtml(textoEstado(estado, tipo))}</h2>
          <p class="text-soft mb-0">${cancelado ? 'El pedido fue cancelado por el restaurante.' : 'Sigue tu pedido en tiempo real desde la web pública.'}</p>
        </div>
        <span class="status-badge ${cancelado ? 'cancelado' : ''}">${escapeHtml(estado)}</span>
      </div>

      <div class="status-timeline ${cancelado ? 'is-cancelled' : ''}">
        ${pasos.map((paso, index) => `
          <div class="status-step ${index <= activo && !cancelado ? 'active' : ''}">
            <div class="status-dot"><i class="bi ${paso.icono}"></i></div>
            <strong>${escapeHtml(paso.titulo)}</strong>
            <span>${escapeHtml(paso.detalle)}</span>
          </div>
        `).join('')}
      </div>

      <div class="row g-3 mt-4">
        <div class="col-md-6 col-xl-3"><div class="status-info-box"><i class="bi bi-bag"></i><span>Tipo</span><strong>${escapeHtml(tipo)}</strong></div></div>
        <div class="col-md-6 col-xl-3"><div class="status-info-box"><i class="bi bi-wallet2"></i><span>Pago</span><strong>${escapeHtml(estadoPago)}</strong></div></div>
        <div class="col-md-6 col-xl-3"><div class="status-info-box"><i class="bi bi-credit-card"></i><span>Método</span><strong>${escapeHtml(metodoPago)}</strong></div></div>
        <div class="col-md-6 col-xl-3"><div class="status-info-box"><i class="bi bi-cash-coin"></i><span>Total</span><strong>${money(total)}</strong></div></div>
      </div>

      <div class="row g-3 mt-2">
        <div class="col-lg-7">
          <div class="status-detail-card h-100">
            <h5><i class="bi bi-list-check text-warning"></i> Resumen del pedido</h5>
            ${items.length ? items.map(item => `
              <div class="status-product-line">
                <span>${escapeHtml(item.nombre)} <small>x${item.cantidad}</small></span>
                <strong>${money(Number(item.precio) * Number(item.cantidad))}</strong>
              </div>
            `).join('') : '<p class="text-soft mb-0">El detalle visual se muestra cuando consultas el último pedido registrado desde este navegador.</p>'}
          </div>
        </div>
        <div class="col-lg-5">
          <div class="status-detail-card h-100">
            <h5><i class="bi bi-info-circle text-warning"></i> Datos útiles</h5>
            <div class="small text-soft mb-2"><strong>Cliente:</strong> ${escapeHtml(local?.cliente || 'Registrado')}</div>
            <div class="small text-soft mb-2"><strong>Dirección:</strong> ${escapeHtml(tipo === 'DELIVERY' ? direccion : 'Recojo en tienda')}</div>
            <div class="small text-soft mb-2"><strong>Observación:</strong> ${escapeHtml(observacionLimpia || 'Sin observaciones')}</div>
            <a class="btn btn-chifa-outline btn-sm mt-2" target="_blank" rel="noopener" href="https://wa.me/51947735057?text=${encodeURIComponent('Hola, quiero consultar sobre mi pedido #' + pedido.idPedido)}">
              <i class="bi bi-whatsapp"></i> Consultar por WhatsApp
            </a>
          </div>
        </div>
      </div>
    `;
  }

  function setReservaMinDate() {
    const fecha = $('#reservaFecha');
    if (fecha) fecha.min = new Date().toISOString().slice(0, 10);
  }

  function escapeHtml(value) {
    return String(value || '')
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#039;');
  }

  document.addEventListener('DOMContentLoaded', () => {
    bindNavigation();
    bindFilters();
    bindDocumentFields();
    bindPhoneFields();
    $('#checkoutForm').addEventListener('submit', registrarPedido);
    $('#reserveForm').addEventListener('submit', registrarReserva);
    const estadoForm = $('#estadoForm');
    if (estadoForm) {
      estadoForm.addEventListener('submit', (event) => {
        event.preventDefault();
        consultarEstadoPedido(true);
      });
    }
    $('#btnActualizarEstado').addEventListener('click', () => consultarEstadoPedido(true));
    $('#btnVerEstadoPedido').addEventListener('click', () => abrirEstadoPedido($('#btnVerEstadoPedido').dataset.idPedido));
    setReservaMinDate();
    updatePaymentAndDeliveryFields();
    renderCarts();
    loadProducts();
    showView((location.hash || '#inicio').replace('#', '') || 'inicio');
  });
})();
