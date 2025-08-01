import java.io.*;
import java.net.*;
import java.util.*;

public final class ServidorWeb {
    public static void main(String argv[]) throws Exception {
        int puerto = 6789;
        ServerSocket socketDeEscucha = new ServerSocket(puerto);

        while (true) {
            Socket socketDeConexion = socketDeEscucha.accept();
            SolicitudHttp solicitud = new SolicitudHttp(socketDeConexion);
            Thread hilo = new Thread(solicitud);
            hilo.start();
        }
    }
}

final class SolicitudHttp implements Runnable {
    final static String CRLF = "\r\n";
    Socket socket;

    public SolicitudHttp(Socket socket) {
        this.socket = socket;
    }

    public void run() {
        try {
            proceseSolicitud();
        } catch (Exception e) {
            System.out.println("Error procesando solicitud: " + e);
        }
    }

    private void proceseSolicitud() throws Exception {
        DataOutputStream os = new DataOutputStream(socket.getOutputStream());
        BufferedReader br = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        String lineaDeSolicitud = br.readLine();
        System.out.println();
        System.out.println("Línea de solicitud: " + lineaDeSolicitud);

        String lineaDelHeader;
        while ((lineaDelHeader = br.readLine()).length() != 0) {
            System.out.println("Header: " + lineaDelHeader);
        }

        // Extrae el nombre del archivo solicitado
        StringTokenizer partesLinea = new StringTokenizer(lineaDeSolicitud);
        partesLinea.nextToken(); // Método (GET)
        String nombreArchivo = partesLinea.nextToken();
        nombreArchivo = "." + nombreArchivo; // Ruta local relativa

        // Intenta abrir el archivo
        FileInputStream fis = null;
        boolean existeArchivo = true;

        try {
            fis = new FileInputStream(nombreArchivo);
        } catch (FileNotFoundException e) {
            existeArchivo = false;
        }

        // Construye la respuesta HTTP
        String lineaDeEstado;
        String lineaDeTipoContenido;
        String cuerpoMensaje = null;

        if (existeArchivo) {
            lineaDeEstado = "HTTP/1.0 200 OK" + CRLF;
            lineaDeTipoContenido = "Content-Type: " + contentType(nombreArchivo) + CRLF;
        } else {
            lineaDeEstado = "HTTP/1.0 404 Not Found" + CRLF;
            lineaDeTipoContenido = "Content-Type: text/html" + CRLF;
            cuerpoMensaje = "<HTML><HEAD><TITLE>404 Not Found</TITLE></HEAD>" +
                    "<BODY><b>404</b> Not Found</BODY></HTML>";
        }

        // Envía línea de estado
        os.writeBytes(lineaDeEstado);
        // Envía content-type
        os.writeBytes(lineaDeTipoContenido);
        // Línea vacía (fin de headers)
        os.writeBytes(CRLF);

        // Envía cuerpo
        if (existeArchivo) {
            enviarBytes(fis, os);
            fis.close();
        } else {
            os.writeBytes(cuerpoMensaje);
        }

        // Cierra streams y socket
        os.close();
        br.close();
        socket.close();
    }

    private static void enviarBytes(FileInputStream fis, OutputStream os) throws Exception {
        byte[] buffer = new byte[1024];
        int bytes = 0;
        while ((bytes = fis.read(buffer)) != -1) {
            os.write(buffer, 0, bytes);
        }
    }

    private static String contentType(String nombreArchivo) {
        if (nombreArchivo.endsWith(".htm") || nombreArchivo.endsWith(".html")) {
            return "text/html";
        }
        if (nombreArchivo.endsWith(".jpg") || nombreArchivo.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (nombreArchivo.endsWith(".gif")) {
            return "image/gif";
        }
        if (nombreArchivo.endsWith(".png")) {
            return "image/png";
        }
        return "application/octet-stream";
    }
}
