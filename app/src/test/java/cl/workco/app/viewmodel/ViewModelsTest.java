package cl.workco.app.viewmodel;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.SavedStateHandle;
import cl.workco.app.data.AuthRepositorio;
import cl.workco.app.data.ComunidadRepositorio;
import cl.workco.app.data.ConexionRepositorio;
import cl.workco.app.data.PerfilRepositorio;
import cl.workco.app.data.ProyectoRepositorio;
import cl.workco.app.data.Receptor;
import cl.workco.app.data.Resultado;
import cl.workco.app.data.Suscripcion;
import cl.workco.app.model.Comunidad;
import cl.workco.app.model.ListaProyectos;
import cl.workco.app.model.Perfil;
import cl.workco.app.model.Proyecto;
import cl.workco.app.model.Usuario;
import cl.workco.app.model.Validaciones;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public class ViewModelsTest {
    @Rule public final InstantTaskExecutorRule regla = new InstantTaskExecutorRule();

    private final AuthFalso auth = new AuthFalso();
    private final ConexionFalsa conexion = new ConexionFalsa();
    private final ProyectosFalsos proyectos = new ProyectosFalsos();

    @Test public void credencialesInvalidasNoLleganAFirebase() {
        AutenticacionViewModel vm = new AutenticacionViewModel(auth, conexion);
        vm.registrar("correo", "123", "456");
        assertEquals(0, auth.intentos);
        assertEquals(3, vm.getErrores().getValue().size());
    }

    @Test public void ingresoPendienteBloqueaSegundoIntentoYSeRecuperaDelError() {
        AutenticacionViewModel vm = new AutenticacionViewModel(auth, conexion);
        vm.ingresar("  usuario@test.cl  ", "123456");
        vm.ingresar("usuario@test.cl", "123456");
        assertEquals(1, auth.intentos);
        assertEquals("usuario@test.cl", auth.correo);
        assertTrue(vm.getOcupado().getValue());
        auth.respuesta.recibir(Resultado.fallo("Credenciales incorrectas"));
        assertFalse(vm.getOcupado().getValue());
        assertEquals("Credenciales incorrectas", vm.getMensajes().getValue().consumir());
        assertNull(vm.getMensajes().getValue().consumir());
    }

    @Test public void validacionDeProyectoRespetaLimitesYEstados() {
        assertTrue(Validaciones.proyecto("T".repeat(80), "D".repeat(500), "C".repeat(40), "Activo").isEmpty());
        assertEquals(4, Validaciones.proyecto("T".repeat(81), " ", "C".repeat(41), "Otro").size());
    }

    @Test public void listaOrdenaTitulosNulosYDescartaEscuchasCanceladas() {
        ProyectosViewModel vm = new ProyectosViewModel(auth, conexion, proyectos);
        vm.iniciar();
        Receptor<ListaProyectos> vieja = proyectos.escucha;
        vm.detener();
        assertEquals(1, proyectos.cancelaciones);
        vieja.recibir(Resultado.exito(lista(proyecto("viejo", "Viejo"))));
        assertTrue(vm.getProyectos().getValue().isEmpty());
        vm.iniciar();
        proyectos.escucha.recibir(Resultado.exito(lista(proyecto("z", "Zeta"), proyecto("n", null), proyecto("a", "Alfa"))));
        assertEquals("n", vm.getProyectos().getValue().get(0).getId());
        assertEquals("a", vm.getProyectos().getValue().get(1).getId());
    }

    @Test public void respuestaDeOtraSesionNoSeMuestra() {
        ProyectosViewModel vm = new ProyectosViewModel(auth, conexion, proyectos);
        vm.iniciar();
        auth.usuario = new Usuario("otra", "otra@test.cl", null);
        proyectos.escucha.recibir(Resultado.exito(lista(proyecto("id", "Ajeno"))));
        assertTrue(vm.getProyectos().getValue().isEmpty());
    }

    @Test public void noEliminaSinConexionNiProyectosAjenos() {
        ProyectosViewModel vm = new ProyectosViewModel(auth, conexion, proyectos);
        conexion.internet = false;
        vm.eliminar(proyecto("id", "Propio"));
        conexion.internet = true;
        vm.eliminar(new Proyecto("id2", "otra", "Ajeno", "D", "C", "Activo"));
        assertEquals(0, proyectos.eliminaciones);
    }

    @Test public void formularioConservaIdYBorradorAlRestaurarYNoDuplicaGuardado() {
        SavedStateHandle estado = new SavedStateHandle();
        ProyectoFormViewModel vm = new ProyectoFormViewModel(auth, conexion, proyectos, estado);
        vm.inicializar(null);
        vm.cambiarCampo("title", "Proyecto"); vm.cambiarCampo("description", "Descripción"); vm.cambiarCampo("category", "Java");
        vm.guardar(); vm.guardar();
        assertEquals(1, proyectos.guardados);
        assertTrue(vm.getGuardando().getValue());
        ProyectoFormViewModel restaurado = new ProyectoFormViewModel(auth, conexion, proyectos, estado);
        restaurado.inicializar(null);
        assertEquals(1, proyectos.idsGenerados);
        assertEquals("Proyecto", restaurado.getCampo("title"));
        proyectos.guardado.recibir(Resultado.exito(null));
        assertFalse(vm.getGuardando().getValue());
        assertNotNull(vm.getFinalizar().getValue().consumir());
    }

    @Test public void edicionRechazaDocumentoDeOtraCuenta() {
        ProyectoFormViewModel vm = new ProyectoFormViewModel(auth, conexion, proyectos, new SavedStateHandle());
        vm.inicializar("ajeno"); vm.cargar();
        proyectos.obtenido.recibir(Resultado.exito(new Proyecto("ajeno", "otra", "A", "D", "C", "Activo")));
        assertFalse(vm.getCargado().getValue());
        assertNotNull(vm.getFinalizar().getValue().consumir());
    }

    @Test public void comunidadExcluyePropiosYDescartaRespuestaAnterior() {
        ComunidadFalsa repo = new ComunidadFalsa();
        ComunidadViewModel vm = new ComunidadViewModel(auth, conexion, repo);
        vm.cargar();
        Receptor<Comunidad> vieja = repo.respuesta;
        vm.detener(); vm.cargar();
        vieja.recibir(Resultado.fallo("viejo"));
        assertTrue(vm.getCargando().getValue());
        repo.respuesta.recibir(Resultado.exito(new Comunidad(Arrays.asList(proyecto("1", "Mío"),
                new Proyecto("2", "otra", "Otro", "D", "C", "Activo")), Collections.emptyMap())));
        assertEquals(1, vm.getComunidad().getValue().getProyectos().size());
        assertEquals("2", vm.getComunidad().getValue().getProyectos().get(0).getId());
    }

    @Test public void perfilNoSobrescribeBorradorConSnapshotYGuardaUltimoCambioAlSalir() {
        PerfilFalso repo = new PerfilFalso();
        RelojFalso reloj = new RelojFalso();
        PerfilViewModel vm = new PerfilViewModel(auth, conexion, repo, reloj);
        vm.iniciar(); repo.emitir("Original");
        vm.cambiarDescripcion("Primera"); reloj.ejecutar();
        vm.cambiarDescripcion("Última");
        repo.emitir("Primera");
        assertEquals("Última", vm.getDescripcion().getValue());
        vm.detener();
        assertEquals(Arrays.asList("Primera", "Última"), repo.textos);
        repo.respuestas.get(0).recibir(Resultado.exito(null));
        assertEquals("Guardando…", vm.getEstadoGuardado().getValue());
        repo.respuestas.get(1).recibir(Resultado.exito(null));
        assertEquals("Guardado", vm.getEstadoGuardado().getValue());
    }

    @Test public void perfilPermiteReintentarUnGuardadoFallido() {
        PerfilFalso repo = new PerfilFalso();
        PerfilViewModel vm = new PerfilViewModel(auth, conexion, repo, new RelojFalso());
        vm.iniciar(); repo.emitir("Original");
        vm.cambiarDescripcion("Nueva"); vm.guardarDescripcion();
        repo.respuestas.get(0).recibir(Resultado.fallo("Sin permiso"));
        vm.guardarDescripcion();
        assertEquals(2, repo.textos.size());
    }

    @Test public void habilidadDuplicadaNoEscribeYErrorNoBorraEntrada() {
        PerfilFalso repo = new PerfilFalso();
        PerfilViewModel vm = new PerfilViewModel(auth, conexion, repo, new RelojFalso());
        vm.iniciar();
        repo.escucha.recibir(Resultado.exito(new Perfil("Nombre", "", Arrays.asList("Java"))));
        vm.agregarHabilidad(" java ");
        assertEquals("Ya la agregaste", vm.getErrorHabilidad().getValue());
        assertEquals(0, repo.agregadas);
        vm.agregarHabilidad("SQL");
        repo.habilidad.recibir(Resultado.fallo("Sin permiso"));
        assertNull(vm.getHabilidadAgregada().getValue());
    }

    private static Proyecto proyecto(String id, String titulo) { return new Proyecto(id, "yo", titulo, "D", "C", "Activo"); }
    private static ListaProyectos lista(Proyecto... datos) { return new ListaProyectos(Arrays.asList(datos), false, false); }

    private static class AuthFalso extends AuthRepositorio {
        Usuario usuario = new Usuario("yo", "yo@test.cl", null);
        int intentos; String correo; Receptor<Usuario> respuesta;
        @Override public Usuario usuarioActual() { return usuario; }
        @Override public void ingresar(String correo, String clave, Receptor<Usuario> receptor) { intentos++; this.correo = correo; respuesta = receptor; }
        @Override public void registrar(String correo, String clave, Receptor<Usuario> receptor) { ingresar(correo, clave, receptor); }
    }
    private static class ConexionFalsa extends ConexionRepositorio {
        boolean internet = true;
        ConexionFalsa() { super(); }
        @Override public boolean hayInternet() { return internet; }
    }
    private static class ProyectosFalsos extends ProyectoRepositorio {
        int idsGenerados, guardados, eliminaciones, cancelaciones;
        Receptor<ListaProyectos> escucha; Receptor<Proyecto> obtenido; Receptor<Void> guardado;
        @Override public String nuevoId() { return "id-" + ++idsGenerados; }
        @Override public Suscripcion escucharPropios(String uid, Receptor<ListaProyectos> receptor) { escucha = receptor; return () -> cancelaciones++; }
        @Override public void guardar(Proyecto p, boolean editar, Receptor<Void> receptor) { guardados++; guardado = receptor; }
        @Override public void eliminar(String id, String uid, Receptor<Void> receptor) { eliminaciones++; }
        @Override public void obtener(String id, Receptor<Proyecto> receptor) { obtenido = receptor; }
    }
    private static class ComunidadFalsa extends ComunidadRepositorio {
        Receptor<Comunidad> respuesta;
        @Override public void cargar(Receptor<Comunidad> receptor) { respuesta = receptor; }
    }
    private static class PerfilFalso extends PerfilRepositorio {
        Receptor<Perfil> escucha; Receptor<Void> habilidad; int agregadas;
        final List<String> textos = new ArrayList<>();
        final List<Receptor<Void>> respuestas = new ArrayList<>();
        @Override public Suscripcion escuchar(String uid, Receptor<Perfil> receptor) { escucha = receptor; return () -> { }; }
        void emitir(String texto) { escucha.recibir(Resultado.exito(new Perfil("Nombre", texto, Collections.emptyList()))); }
        @Override public void guardarDescripcion(String uid, String texto, Receptor<Void> receptor) { textos.add(texto); respuestas.add(receptor); }
        @Override public void agregarHabilidad(String uid, String h, Receptor<Void> receptor) { agregadas++; habilidad = receptor; }
    }
    private static class RelojFalso implements Temporizador {
        Runnable pendiente;
        @Override public void programar(Runnable tarea, long retardoMs) { pendiente = tarea; }
        @Override public void cancelar(Runnable tarea) { if (pendiente == tarea) pendiente = null; }
        void ejecutar() { Runnable tarea = pendiente; pendiente = null; if (tarea != null) tarea.run(); }
    }
}
