package Controllers;

import Dao.ProductoDaoImpl;
import Interface.IProducto;
import Model.EstadoProducto;
import Model.Producto;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(name = "ProductoController", urlPatterns = {"/ProductoController"})
public class ProductoController extends HttpServlet {

    private final IProducto pDao = new ProductoDaoImpl();
    private final Gson gson = new Gson();

    protected void processRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");
        JsonObject jsonResponse = new JsonObject();

        try (PrintWriter out = response.getWriter()) {

            if (action == null) {
                jsonResponse.addProperty("success", false);
                jsonResponse.addProperty("message", "No se envió ninguna acción");
                out.print(gson.toJson(jsonResponse));
                return;
            }

            switch (action) {

                case "listar": {

                    List<Producto> lista = pDao.listar();
                    out.print(gson.toJson(lista));
                    return;
                }

                case "buscar": {

                    int idProducto = Integer.parseInt(request.getParameter("idProducto"));

                    Producto producto = pDao.buscarPorId(idProducto);

                    if (producto != null) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.add("data", gson.toJsonTree(producto));
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Producto no encontrado");
                    }

                    break;
                }

                case "insertar": {

                    Producto producto = new Producto();

                    producto.setIdProducto(Integer.parseInt(request.getParameter("idProducto")));
                    producto.setCodigoProducto(request.getParameter("codigoProducto"));
                    producto.setCategoria(request.getParameter("categoria"));
                    producto.setNombre(request.getParameter("nombre"));
                    producto.setUnidadMedida(request.getParameter("unidadMedida"));
                    producto.setPrecio(new BigDecimal(request.getParameter("precio")));
                    producto.setImagen(request.getParameter("imagen"));
                    producto.setDescripcion(request.getParameter("descripcion"));
                    producto.setEstado(
                            EstadoProducto.valueOf(
                                    request.getParameter("estado").toUpperCase()
                            )
                    );

                    boolean rpta = pDao.registrar(producto);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Producto registrado correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al registrar producto");
                    }

                    break;
                }

                case "actualizar": {

                    Producto producto = new Producto();

                    producto.setIdProducto(Integer.parseInt(request.getParameter("idProducto")));
                    producto.setCodigoProducto(request.getParameter("codigoProducto"));
                    producto.setCategoria(request.getParameter("categoria"));
                    producto.setNombre(request.getParameter("nombre"));
                    producto.setUnidadMedida(request.getParameter("unidadMedida"));
                    producto.setPrecio(new BigDecimal(request.getParameter("precio")));
                    producto.setImagen(request.getParameter("imagen"));
                    producto.setDescripcion(request.getParameter("descripcion"));
                    producto.setEstado(
                            EstadoProducto.valueOf(
                                    request.getParameter("estado").toUpperCase()
                            )
                    );

                    boolean rpta = pDao.actualizar(producto);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Producto actualizado correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al actualizar producto");
                    }

                    break;
                }

                case "eliminar": {

                    int idProducto = Integer.parseInt(request.getParameter("idProducto"));

                    boolean rpta = pDao.eliminar(idProducto);

                    if (rpta) {
                        jsonResponse.addProperty("success", true);
                        jsonResponse.addProperty("message", "Producto eliminado correctamente");
                    } else {
                        jsonResponse.addProperty("success", false);
                        jsonResponse.addProperty("message", "Error al eliminar producto");
                    }

                    break;
                }

                default: {

                    jsonResponse.addProperty("success", false);
                    jsonResponse.addProperty("message", "Acción no reconocida");
                    break;
                }
            }

            out.print(gson.toJson(jsonResponse));

        } catch (Exception e) {

            jsonResponse.addProperty("success", false);
            jsonResponse.addProperty("message", e.getMessage());

            response.getWriter().print(gson.toJson(jsonResponse));
        }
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