package ec.edu.uteq.presus.solicitudes;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Estados del expediente, los mismos del contrato (EstadoSolicitud en docs/api/openapi.yaml). */
public enum EstadoSolicitud {
    REGISTRADA,
    INFORME_ENTREGADO,
    LISTA_PARA_PREDEFENSA,
    CON_OBSERVACIONES,
    EVALUADA;

    /** A qué estados se puede pasar desde cada uno. Cualquier otro cambio responde 409. */
    private static final Map<EstadoSolicitud, Set<EstadoSolicitud>> PERMITIDOS = Map.of(
            REGISTRADA, EnumSet.of(INFORME_ENTREGADO),
            INFORME_ENTREGADO, EnumSet.of(LISTA_PARA_PREDEFENSA, CON_OBSERVACIONES),
            CON_OBSERVACIONES, EnumSet.of(INFORME_ENTREGADO),
            LISTA_PARA_PREDEFENSA, EnumSet.of(EVALUADA, CON_OBSERVACIONES),
            EVALUADA, EnumSet.noneOf(EstadoSolicitud.class));

    public boolean puedePasarA(EstadoSolicitud nuevo) {
        return PERMITIDOS.get(this).contains(nuevo);
    }
}
