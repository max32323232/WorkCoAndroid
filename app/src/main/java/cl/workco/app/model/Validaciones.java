package cl.workco.app.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class Validaciones {
    private static final Pattern CORREO = Pattern.compile("^[A-Za-z0-9+_.%\\-]+@[A-Za-z0-9\\-]+(?:\\.[A-Za-z0-9\\-]+)+$");

    private Validaciones() { }

    public static Map<String, String> credenciales(String nombre, String correo, String clave, String confirmacion) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (nombre != null) {
            String limpio = nombre.trim();
            if (limpio.isEmpty()) errores.put("nombre", "Ingresa tu nombre");
            else if (limpio.length() > 80) errores.put("nombre", "Máximo 80 caracteres");
        }
        if (!CORREO.matcher(correo).matches()) errores.put("email", "Ingresa un correo válido");
        if (clave.trim().isEmpty() || clave.length() < 6) errores.put("password", "Usa al menos 6 caracteres");
        if (confirmacion != null && !clave.equals(confirmacion)) errores.put("confirm", "Las contraseñas no coinciden");
        return errores;
    }

    public static Map<String, String> proyecto(String titulo, String descripcion, String categoria, String estado) {
        Map<String, String> errores = new LinkedHashMap<>();
        campo(errores, "title", titulo, 80);
        campo(errores, "description", descripcion, 500);
        campo(errores, "category", categoria, 40);
        if (!"Activo".equals(estado) && !"Completado".equals(estado) && !"Archivado".equals(estado))
            errores.put("status", "Selecciona un estado válido");
        return errores;
    }

    private static void campo(Map<String, String> errores, String campo, String valor, int max) {
        if (valor.trim().isEmpty() || valor.length() > max)
            errores.put(campo, "Obligatorio: entre 1 y " + max + " caracteres");
    }

    public static boolean institucion(String valor) {
        return valor != null && !valor.trim().isEmpty()
                && valor.length() <= Perfil.MAX_INSTITUCION;
    }

    public static String habilidad(String nueva, List<String> existentes) {
        if (nueva.isEmpty() || nueva.length() > Perfil.MAX_HABILIDAD)
            return "Ingresa una habilidad de 1 a " + Perfil.MAX_HABILIDAD + " caracteres";
        for (String existente : existentes) if (existente.equalsIgnoreCase(nueva)) return "Ya la agregaste";
        return existentes.size() >= Perfil.MAX_HABILIDADES ? "Máximo " + Perfil.MAX_HABILIDADES + " habilidades" : null;
    }
}
