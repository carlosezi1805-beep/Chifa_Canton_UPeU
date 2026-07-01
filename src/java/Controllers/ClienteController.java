package Controllers;

import Dao.ClienteDaoImpl;
import Interface.ICliente;
import Model.Cliente;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(name = "ClienteController", urlPatterns = {"/ClienteController"})
public class ClienteController extends HttpServlet {

    private final ICliente cDao = new ClienteDaoImpl();
    private final Gson gson = new Gson();

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        JsonObject jsonResponse = new JsonObject();

        try (PrintWriter out = response.getWriter()) {

            String action = request.getParameter("action");

            if (action == null) {
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", "No se envió ninguna acción.");
                out.print(gson.toJson(jsonResponse));
                return;
            }

            switch (action) {

                case "listar": {
                    List<Cliente> lista = cDao.listar();
                    out.print(gson.toJson(lista));
                    return;
                }

                case "buscar": {
                    int idCliente = Integer.parseInt(request.getParameter("idCliente"));
                    Cliente cliente = cDao.buscarPorId(idCliente);

                    if (cliente != null) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.add("data", gson.toJsonTree(cliente));
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Cliente no encontrado.");
                    }

                    break;
                }

                case "insertar": {
                    Cliente cliente = leerCliente(request);

                    validarCliente(cliente, requiereDireccion(request));

                    boolean rpta = cDao.registrar(cliente);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Cliente registrado correctamente.");
                        jsonResponse.addProperty("idCliente", cliente.getIdCliente());
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "No se pudo registrar el cliente. Verifica que el documento no esté repetido o que los datos sean válidos.");
                    }

                    break;
                }

                case "actualizar": {
                    Cliente cliente = leerCliente(request);

                    validarCliente(cliente, requiereDireccion(request));

                    boolean rpta = cDao.actualizar(cliente);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Cliente actualizado correctamente.");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "No se pudo actualizar el cliente. Verifica que los datos sean válidos.");
                    }

                    break;
                }

                case "eliminar": {
                    int idCliente = Integer.parseInt(request.getParameter("idCliente"));
                    boolean rpta = cDao.eliminar(idCliente);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Cliente eliminado correctamente.");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al eliminar cliente.");
                    }

                    break;
                }

                default: {
                    jsonResponse.addProperty("success", false);
                    jsonResponse.addProperty("message", "Acción no reconocida.");
                    break;
                }
            }

            out.print(gson.toJson(jsonResponse));

        } catch (Exception e) {
            jsonResponse = new JsonObject();
            jsonResponse.addProperty("success", false);

            String mensaje = e.getMessage();
            if (mensaje == null || mensaje.trim().equals("")) {
                mensaje = "Ocurrió un error inesperado en ClienteController.";
            }

            jsonResponse.addProperty("message", mensaje);
            response.getWriter().print(gson.toJson(jsonResponse));
        }
    }

    private Cliente leerCliente(HttpServletRequest request) {
        Cliente cliente = new Cliente();

        cliente.setIdCliente(parseIntOpcional(request.getParameter("idCliente")));
        cliente.setTipoDocumento(normalizarTexto(request.getParameter("tipoDocumento")));
        cliente.setNumeroDocumento(limpiarTexto(request.getParameter("numeroDocumento")).toUpperCase());
        cliente.setNombresCompletos(limpiarTexto(request.getParameter("nombresCompletos")));
        cliente.setEmail(limpiarTexto(request.getParameter("email")));
        cliente.setTelefono(limpiarTexto(request.getParameter("telefono")));
        cliente.setDireccion(limpiarTexto(request.getParameter("direccion")));

        return cliente;
    }

    private void validarCliente(Cliente cliente, boolean direccionObligatoria) {
        String tipoDocumento = normalizarTexto(cliente.getTipoDocumento());
        String numeroDocumento = limpiarTexto(cliente.getNumeroDocumento()).toUpperCase();
        String nombres = limpiarTexto(cliente.getNombresCompletos());
        String telefono = limpiarTexto(cliente.getTelefono());
        String direccion = limpiarTexto(cliente.getDireccion());

        if (nombres.equals("")) {
            throw new IllegalArgumentException("Ingresa los nombres completos del cliente.");
        }

        if (telefono.equals("")) {
            throw new IllegalArgumentException("Ingresa el teléfono del cliente.");
        }

        if (direccionObligatoria && direccion.equals("")) {
            throw new IllegalArgumentException("Ingresa la dirección para delivery.");
        }

        if (tipoDocumento.equals("")) {
            throw new IllegalArgumentException("Selecciona el tipo de documento.");
        }

        if (numeroDocumento.equals("")) {
            throw new IllegalArgumentException("Ingresa el número de documento.");
        }

        if (tipoDocumento.equals("DNI")) {
            if (!numeroDocumento.matches("\\d{8}")) {
                throw new IllegalArgumentException("El DNI debe tener exactamente 8 números.");
            }
            return;
        }

        if (tipoDocumento.equals("RUC")) {
            if (!numeroDocumento.matches("\\d{11}")) {
                throw new IllegalArgumentException("El RUC debe tener exactamente 11 números.");
            }
            return;
        }

        if (tipoDocumento.equals("CARNET")) {
            if (!numeroDocumento.matches("[A-Z0-9]{9}")) {
                throw new IllegalArgumentException("El carnet debe tener exactamente 9 caracteres, solo letras y números.");
            }
            return;
        }

        if (tipoDocumento.equals("PASAPORTE")) {
            if (!numeroDocumento.matches("[A-Z0-9]{6,12}")) {
                throw new IllegalArgumentException("El pasaporte debe tener entre 6 y 12 caracteres, solo letras y números.");
            }
            return;
        }

        throw new IllegalArgumentException("Tipo de documento no válido.");
    }

    private boolean requiereDireccion(HttpServletRequest request) {
        String valor = limpiarTexto(request.getParameter("requiereDireccion"));
        String obligatorio = limpiarTexto(request.getParameter("direccionObligatoria"));

        return valor.equalsIgnoreCase("true") || valor.equals("1")
                || obligatorio.equalsIgnoreCase("true") || obligatorio.equals("1");
    }

    private String limpiarTexto(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.trim();
    }

    private String normalizarTexto(String valor) {
        return limpiarTexto(valor)
                .toUpperCase()
                .replace("Á", "A")
                .replace("É", "E")
                .replace("Í", "I")
                .replace("Ó", "O")
                .replace("Ú", "U")
                .replace("Ñ", "N");
    }

    private int parseIntOpcional(String valor) {
        if (valor == null || valor.trim().equals("")) {
            return 0;
        }
        return Integer.parseInt(valor.trim());
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processRequest(request, response);
    }
}
