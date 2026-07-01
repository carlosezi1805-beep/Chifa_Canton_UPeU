const formLogin = document.getElementById('formLogin');
const loginAlert = document.getElementById('loginAlert');
const btnVerPassword = document.getElementById('btnVerPassword');
const passwordInput = document.getElementById('password');
const btnRegistroSeguro = document.getElementById('btnRegistroSeguro');
const btnOlvide = document.getElementById('btnOlvide');
let loginSecurityCounter = document.getElementById('loginSecurityCounter');
let lockCountdownInterval = null;

// Si por alguna razón el HTML cargado no trae el contenedor del contador,
// lo creamos desde JavaScript para que el contador siempre se pueda ver.
if (!loginSecurityCounter && formLogin) {
    loginSecurityCounter = document.createElement('div');
    loginSecurityCounter.id = 'loginSecurityCounter';
    loginSecurityCounter.className = 'login-security-counter d-none';
    loginSecurityCounter.setAttribute('aria-live', 'polite');
    formLogin.insertBefore(loginSecurityCounter, formLogin.querySelector('.secure-note'));
}

function mostrarAlerta(tipo, mensaje) {
    loginAlert.className = `alert alert-${tipo} mt-3 mb-0`;
    loginAlert.textContent = mensaje;
}

function formatearTiempo(segundos) {
    segundos = Math.max(0, Number(segundos || 0));
    const min = Math.floor(segundos / 60);
    const sec = segundos % 60;
    return `${String(min).padStart(2, '0')}:${String(sec).padStart(2, '0')}`;
}

function botonSubmit() {
    return formLogin.querySelector('button[type="submit"]');
}

function limpiarContadorSeguridad() {
    if (lockCountdownInterval) {
        clearInterval(lockCountdownInterval);
        lockCountdownInterval = null;
    }

    if (loginSecurityCounter) {
        loginSecurityCounter.classList.add('d-none');
        loginSecurityCounter.textContent = '';
        loginSecurityCounter.style.display = '';
    }

    botonSubmit().disabled = false;
}

function mostrarIntentos(data) {
    if (!loginSecurityCounter || !data.failedAttempts || data.locked) {
        return;
    }

    const max = data.maxAttempts || 5;
    const restantes = data.remainingAttempts ?? Math.max(0, max - data.failedAttempts);

    loginSecurityCounter.classList.remove('d-none');
    loginSecurityCounter.style.display = 'block';
    loginSecurityCounter.textContent = `Intentos fallidos: ${data.failedAttempts}/${max}. Te quedan ${restantes} intento(s).`;
}

function iniciarContadorBloqueo(data) {
    let segundos = Number(data.remainingSeconds || 0);
    const minutosBloqueo = Number(data.lockMinutes || Math.ceil(segundos / 60) || 2);
    const nivel = Number(data.lockLevel || 1);
    const boton = botonSubmit();

    // Respaldo: si el backend no mandara segundos por algún motivo,
    // usamos los minutos de bloqueo para no dejar la pantalla sin contador.
    if (segundos <= 0 && minutosBloqueo > 0) {
        segundos = minutosBloqueo * 60;
    }

    if (lockCountdownInterval) {
        clearInterval(lockCountdownInterval);
    }

    boton.disabled = true;

    if (loginSecurityCounter) {
        loginSecurityCounter.classList.remove('d-none');
        loginSecurityCounter.style.display = 'block';
    }

    const pintar = () => {
        const tiempo = formatearTiempo(segundos);
        mostrarAlerta('danger', `Acceso bloqueado temporalmente. Tiempo restante: ${tiempo}.`);
        if (loginSecurityCounter) {
            loginSecurityCounter.textContent = `Bloqueo ${nivel}: ${tiempo} restantes. Duración aplicada: ${minutosBloqueo} min.`;
        }
    };

    pintar();

    lockCountdownInterval = setInterval(() => {
        segundos -= 1;

        if (segundos <= 0) {
            clearInterval(lockCountdownInterval);
            lockCountdownInterval = null;
            boton.disabled = false;
            mostrarAlerta('info', 'Ya puedes intentar iniciar sesión nuevamente.');
            if (loginSecurityCounter) {
                loginSecurityCounter.classList.remove('d-none');
                loginSecurityCounter.style.display = 'block';
                loginSecurityCounter.textContent = 'El bloqueo terminó. Puedes volver a intentar.';
            }
            return;
        }

        pintar();
    }, 1000);
}

btnVerPassword.addEventListener('click', () => {
    passwordInput.type = passwordInput.type === 'password' ? 'text' : 'password';
});

btnRegistroSeguro.addEventListener('click', () => {
    limpiarContadorSeguridad();
    mostrarAlerta('warning', 'Por seguridad, solo el ADMINISTRADOR puede registrar usuarios desde el panel interno.');
});

btnOlvide.addEventListener('click', () => {
    limpiarContadorSeguridad();
    mostrarAlerta('info', 'Solicita al administrador que actualice tu contraseña desde Usuarios y Roles.');
});

formLogin.addEventListener('submit', async (event) => {
    event.preventDefault();

    const usuario = document.getElementById('usuario').value.trim();
    const password = passwordInput.value.trim();

    if (!usuario || !password) {
        limpiarContadorSeguridad();
        mostrarAlerta('warning', 'Ingresa usuario y contraseña.');
        return;
    }

    const body = new URLSearchParams();
    body.append('action', 'login');
    body.append('usuario', usuario);
    body.append('password', password);

    try {
        const response = await fetch(`../AuthController?_=${Date.now()}`, {
            method: 'POST',
            cache: 'no-store',
            headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'},
            body
        });
        const data = await response.json();

        if (!data.success) {
            if (data.locked) {
                iniciarContadorBloqueo(data);
            } else {
                limpiarContadorSeguridad();
                mostrarAlerta('danger', data.message || 'No se pudo iniciar sesión.');
                mostrarIntentos(data);
            }
            return;
        }

        const rol = data.userData?.rol || '';
        limpiarContadorSeguridad();
        sessionStorage.setItem('chifaUsuarioInterno', JSON.stringify(data.userData));
        mostrarAlerta('success', 'Ingreso correcto. Redirigiendo...');

        const destino = data.redirectUrl || (rol === 'ADMINISTRADOR' ? 'admin.html' : 'login.html');
        setTimeout(() => {
            window.location.href = destino.includes('interno/') ? destino.replace('interno/', '') : destino;
        }, 450);

    } catch (error) {
        mostrarAlerta('danger', 'Error de conexión con el servidor.');
    }
});

async function revisarSesion() {
    try {
        const response = await fetch(`../AuthController?action=session&_=${Date.now()}`, {cache: 'no-store'});
        const data = await response.json();
        if (data.success && data.rol === 'ADMINISTRADOR') {
            window.location.href = 'admin.html';
        }
    } catch (error) {
        // Sin sesión o servidor no disponible. Se mantiene en login.
    }
}

revisarSesion();
