package ir.sootzani.application.exception;

public class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException(String message) {
        super(ErrorCode.ENTITY_NOT_FOUND, message);
    }
}


