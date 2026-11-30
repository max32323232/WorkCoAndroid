package cl.workco.app.data;

import cl.workco.app.model.Usuario;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class AuthRepositorio {
    private FirebaseAuth auth;

    public AuthRepositorio() { }

    private FirebaseAuth auth() {
        if (auth == null) auth = FirebaseAuth.getInstance();
        return auth;
    }

    public Usuario usuarioActual() {
        FirebaseUser u = auth().getCurrentUser();
        return u == null ? null : new Usuario(u.getUid(), u.getEmail(), u.getDisplayName());
    }

    public void ingresar(String correo, String clave, Receptor<Usuario> receptor) {
        auth().signInWithEmailAndPassword(correo, clave).addOnCompleteListener(t -> {
            if (t.isSuccessful()) receptor.recibir(Resultado.exito(usuarioActual()));
            else receptor.recibir(Resultado.fallo(ErroresFirebase.mensaje(t.getException())));
        });
    }

    public void registrar(String correo, String clave, String nombre, Receptor<Usuario> receptor) {
        auth().createUserWithEmailAndPassword(correo, clave).addOnCompleteListener(t -> {
            if (!t.isSuccessful()) {
                receptor.recibir(Resultado.fallo(ErroresFirebase.mensaje(t.getException())));
                return;
            }
            FirebaseUser user = auth().getCurrentUser();
            if (user == null) {
                receptor.recibir(Resultado.fallo("No se pudo crear la cuenta."));
                return;
            }
            String uid = user.getUid();

            // Best-effort: refleja el nombre en FirebaseAuth para lecturas rápidas (no bloqueante)
            UserProfileChangeRequest perfil = new UserProfileChangeRequest.Builder()
                    .setDisplayName(nombre).build();
            user.updateProfile(perfil);

            // Fuente de verdad: documento en "usuarios" (misma colección que lee PerfilRepositorio)
            Map<String, Object> datos = new HashMap<>();
            datos.put("nombre", nombre);
            FirebaseFirestore.getInstance()
                    .collection("usuarios").document(uid)
                    .set(datos)
                    .addOnCompleteListener(tf -> {
                        if (tf.isSuccessful()) {
                            receptor.recibir(Resultado.exito(usuarioActual()));
                        } else {
                            cerrarSesion();

                            receptor.recibir(Resultado.fallo(
                                    ErroresFirebase.mensaje(tf.getException())));
                        }
                    });
        });
    }

    public void cerrarSesion() { auth().signOut(); }
}
