package co.cun.gastos.common;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Convierte los errores en respuestas JSON claras: 400 datos inválidos, 401 credenciales, 404 no existe, 409 conflicto.
 *
 * @author jmedina
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /** Un dato del cuerpo no cumple las reglas: devuelve cuáles campos fallaron. @author jmedina */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> invalid(MethodArgumentNotValidException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> fields.put(f.getField(), f.getDefaultMessage()));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Datos inválidos");
        body.put("fields", fields);
        return ResponseEntity.badRequest().body(body);
    }

    /** El cuerpo no es un JSON legible (por ejemplo una fecha mal escrita). @author jmedina */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException e) {
        return build(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no tiene el formato esperado");
    }

    /** Recurso inexistente o que pertenece a otro usuario. @author jmedina */
    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<Map<String, Object>> notFound(NotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** Regla de negocio incumplida (por ejemplo, una categoría del tipo equivocado). @author jmedina */
    @ExceptionHandler(BusinessException.class)
    ResponseEntity<Map<String, Object>> business(BusinessException e) {
        return build(e.status(), e.getMessage());
    }

    /** Valor repetido en una columna única. @author jmedina */
    @ExceptionHandler(DuplicateKeyException.class)
    ResponseEntity<Map<String, Object>> duplicate(DuplicateKeyException e) {
        return build(HttpStatus.CONFLICT, "Ya existe un registro con esos datos");
    }

    /** Otra restricción de la base (por ejemplo borrar una categoría con movimientos). @author jmedina */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Map<String, Object>> integrity(DataIntegrityViolationException e) {
        return build(HttpStatus.CONFLICT, "La operación choca con datos relacionados");
    }

    private ResponseEntity<Map<String, Object>> build(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", message);
        return ResponseEntity.status(status).body(body);
    }
}
