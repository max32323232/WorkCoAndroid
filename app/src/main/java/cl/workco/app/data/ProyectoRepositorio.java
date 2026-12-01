package cl.workco.app.data;

import cl.workco.app.model.ListaProyectos;
import cl.workco.app.model.Proyecto;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Source;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProyectoRepositorio {
    public static final String COLLECTION_NAME = "proyectos";
    private FirebaseFirestore db;

    private FirebaseFirestore db() {
        if (db == null) db = FirebaseFirestore.getInstance();
        return db;
    }

    public String nuevoId() { return db().collection(COLLECTION_NAME).document().getId(); }

    public Suscripcion escucharPropios(String uid, Receptor<ListaProyectos> receptor) {
        ListenerRegistration registro = db().collection(COLLECTION_NAME).whereEqualTo("userId", uid)
                .addSnapshotListener(MetadataChanges.INCLUDE, (snapshot, error) -> {
                    if (error != null) { receptor.recibir(Resultado.fallo(ErroresFirebase.mensaje(error))); return; }
                    if (snapshot == null) return;
                    List<Proyecto> proyectos = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Proyecto p = doc.toObject(Proyecto.class);
                        if (p != null && uid.equals(p.getUserId())) {
                            p.setId(doc.getId());
                            proyectos.add(p);
                        }
                    }
                    receptor.recibir(Resultado.exito(new ListaProyectos(proyectos,
                            snapshot.getMetadata().isFromCache(), snapshot.getMetadata().hasPendingWrites())));
                });
        return registro::remove;
    }

    public void obtener(String id, Receptor<Proyecto> receptor) {
        db().collection(COLLECTION_NAME).document(id).get(Source.SERVER).addOnCompleteListener(t -> {
            if (!t.isSuccessful()) { receptor.recibir(Resultado.fallo(ErroresFirebase.mensaje(t.getException()))); return; }
            Proyecto p = t.getResult().toObject(Proyecto.class);
            if (p != null) p.setId(t.getResult().getId());
            receptor.recibir(Resultado.exito(p));
        });
    }

    public void guardar(Proyecto p, boolean editar, Receptor<Void> receptor) {
        if (!sesionValida(p.getUserId())) {
            receptor.recibir(Resultado.fallo("Tu sesión no es válida. Vuelve a iniciar sesión.")); return;
        }
        Map<String, Object> cambios = new HashMap<>();
        cambios.put("titulo", p.getTitulo());
        cambios.put("descripcion", p.getDescripcion());
        cambios.put("categoria", p.getCategoria());
        cambios.put("favorito", p.isFavorito());
        cambios.put("estado", p.getEstado());
        cambios.put("institucion", p.getInstitucion());
        if (!editar) cambios.put("userId", p.getUserId());
        (editar ? db().collection(COLLECTION_NAME).document(p.getId()).update(cambios)
                : db().collection(COLLECTION_NAME).document(p.getId()).set(cambios))
                .addOnCompleteListener(t -> receptor.recibir(t.isSuccessful() ? Resultado.exito(null)
                        : Resultado.fallo(ErroresFirebase.mensaje(t.getException()))));
    }

    public void eliminar(String id, String uid, Receptor<Void> receptor) {
        if (!sesionValida(uid)) {
            receptor.recibir(Resultado.fallo("Tu sesión no es válida. Vuelve a iniciar sesión.")); return;
        }
        db().collection(COLLECTION_NAME).document(id).delete().addOnCompleteListener(t ->
                receptor.recibir(t.isSuccessful() ? Resultado.exito(null)
                        : Resultado.fallo(ErroresFirebase.mensaje(t.getException()))));
    }

    private boolean sesionValida(String uid) {
        return FirebaseAuth.getInstance().getCurrentUser() != null
                && FirebaseAuth.getInstance().getCurrentUser().getUid().equals(uid);
    }

    public void marcarFavorito(String id, String uid, boolean favorito, Receptor<Void> receptor) {
        if (!sesionValida(uid)) {
            receptor.recibir(Resultado.fallo("Tu sesión no es válida. Vuelve a iniciar sesión."));
            return;
        }
        db().collection(COLLECTION_NAME).document(id).update("favorito", favorito)
                .addOnCompleteListener(t -> receptor.recibir(
                        t.isSuccessful() ? Resultado.exito(null)
                                : Resultado.fallo(ErroresFirebase.mensaje(t.getException()))));
    }
}
