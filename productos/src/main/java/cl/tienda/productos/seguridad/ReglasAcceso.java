package cl.tienda.productos.seguridad;

import org.springframework.util.MultiValueMap;

// Decide, según el método y la ruta, qué se exige para poder llamar a cada endpoint.
// Es una clase pura (sin Spring) para poder probarla fácilmente. Lo que no está listado se bloquea:
// cualquier ruta /api/** desconocida solo la puede usar un ADMIN.
public final class ReglasAcceso {

    public enum Tipo {
        PUBLICO,      // cualquiera, sin token
        AUTENTICADO,  // cualquier usuario con sesión
        ADMIN,        // solo rol ADMIN
        PROPIO        // el dueño del recurso (o un ADMIN)
    }

    // usuarioId / correo: a quién pertenece el recurso (solo en PROPIO).
    public record Regla(Tipo tipo, Long usuarioId, String correo) {
        static Regla de(Tipo tipo) {
            return new Regla(tipo, null, null);
        }
    }

    private ReglasAcceso() {
    }

    public static Regla evaluar(String metodo, String ruta, MultiValueMap<String, String> consulta) {
        String[] p = ruta.replaceAll("^/+|/+$", "").split("/"); // ["api", "recurso", ...]
        if ("OPTIONS".equals(metodo)) {
            return Regla.de(Tipo.PUBLICO);
        }
        if (p.length < 2 || !"api".equals(p[0])) {
            return Regla.de(Tipo.PUBLICO); // fuera de /api no hay rutas (el Gateway devuelve 404)
        }
        boolean get = "GET".equals(metodo);

        switch (p[1]) {
            case "usuarios":
                if (p.length == 3 && "POST".equals(metodo) && (p[2].equals("login") || p[2].equals("registro"))) {
                    return Regla.de(Tipo.PUBLICO);
                }
                if (p.length == 2) {
                    return Regla.de(Tipo.ADMIN);
                }
                Long id = numero(p[2]);
                if (id == null) {
                    return Regla.de(Tipo.ADMIN);
                }
                boolean accionDeAdmin = ("PUT".equals(metodo) && p.length == 4 && (p[3].equals("rol") || p[3].equals("activo")))
                        || ("DELETE".equals(metodo) && p.length == 3);
                return accionDeAdmin ? Regla.de(Tipo.ADMIN) : new Regla(Tipo.PROPIO, id, null);

            case "productos":
                return Regla.de(get ? Tipo.PUBLICO : Tipo.ADMIN);

            case "pedidos":
                if (get) {
                    Long dueno = numero(consulta.getFirst("usuarioId"));
                    return dueno != null ? new Regla(Tipo.PROPIO, dueno, null) : Regla.de(Tipo.ADMIN);
                }
                if ("POST".equals(metodo) && p.length == 2) {
                    return Regla.de(Tipo.AUTENTICADO);
                }
                if ("PUT".equals(metodo) && p.length == 4 && p[3].equals("cancelar")) {
                    return Regla.de(Tipo.AUTENTICADO);
                }
                return Regla.de(Tipo.ADMIN); // cambiar estado, etc.

            case "carrito":
                Long dueño = p.length > 2 ? numero(p[2]) : null;
                return dueño != null ? new Regla(Tipo.PROPIO, dueño, null) : Regla.de(Tipo.ADMIN);

            case "contactos":
                if ("POST".equals(metodo) && p.length == 2) {
                    return Regla.de(Tipo.PUBLICO); // el formulario de contacto lo puede usar cualquiera
                }
                if (get && p.length == 2) {
                    String correo = consulta.getFirst("correo");
                    return correo != null && !correo.isBlank() ? new Regla(Tipo.PROPIO, null, correo) : Regla.de(Tipo.ADMIN);
                }
                return Regla.de(Tipo.ADMIN); // responder, cambiar estado

            case "resenas":
                return Regla.de(get ? Tipo.PUBLICO : Tipo.AUTENTICADO);

            default:
                return Regla.de(Tipo.ADMIN);
        }
    }

    private static Long numero(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return Long.valueOf(texto);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
