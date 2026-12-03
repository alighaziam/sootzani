package ir.sootzani.biz.service.ocr;

import ir.sootzani.beans.dto.tax.OcrUploadResponse;
import org.springframework.web.multipart.MultipartFile;

public interface OcrService {
    OcrUploadResponse process(MultipartFile file);
}


