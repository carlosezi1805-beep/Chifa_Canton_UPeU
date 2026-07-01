package Util;

import java.sql.*;

public class ConexionSingleton {

    public static Connection connection;

    public static Connection getConnection() {

        try {

            if (connection == null) {
                Runtime.getRuntime().addShutdownHook(new getClose());
            }

            if (connection == null || connection.isClosed()) {

                Class.forName("oracle.jdbc.OracleDriver");

                connection = DriverManager.getConnection(
                        "jdbc:oracle:thin:@//localhost:1521/XE",
                        "chifacanton",
                        "canton2026"
                );

                System.out.println("Conectado a Oracle");
            }

            return connection;

        } catch (ClassNotFoundException | SQLException e) {
            throw new RuntimeException("Conexión fallida: " + e.getMessage(), e);
        }
    }

    static class getClose extends Thread {

        @Override
        public void run() {
            try {
                if (connection != null && !connection.isClosed()) {
                    connection.close();
                }
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }
    }
}