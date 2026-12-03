package ir.sootzani.interfaces.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import ir.sootzani.beans.model.*;
import ir.sootzani.enums.FlightType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/enums")
@Tag(name = "Enum Management", description = "Person, settlement and flight enumerations")
/**
 * کنترلر سرویسی برای ارائه مقادیر ثابت Enum به کاربر و سرویس‌های مشتری.
 * <p>
 * REST controller exposing enumeration values consumed by clients and front-end applications.
 */
public class EnumController {

    @Operation(
            summary = "نوع شخص",
            description = "دریافت لیست انواع شخص (tob) - 1=حقیقی, 2=حقوقی, 3=مشارکت مدنی, 4=اتباع غیر ایرانی",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "لیست انواع شخص با موفقیت برگردانده شد",
                            content = @Content(
                                    schema = @Schema(implementation = EnumDto.class),
                                    examples = @ExampleObject(
                                            name = "نمونه پاسخ موفق",
                                            value = "[\n" +
                                                    "  {\n" +
                                                    "    \"name\": \"NATURAL\",\n" +
                                                    "    \"value\": 1,\n" +
                                                    "    \"persianName\": \"حقیقی\"\n" +
                                                    "  },\n" +
                                                    "  {\n" +
                                                    "    \"name\": \"LEGAL\",\n" +
                                                    "    \"value\": 2,\n" +
                                                    "    \"persianName\": \"حقوقی\"\n" +
                                                    "  },\n" +
                                                    "  {\n" +
                                                    "    \"name\": \"PARTNERSHIP\",\n" +
                                                    "    \"value\": 3,\n" +
                                                    "    \"persianName\": \"مشارکت مدنی\"\n" +
                                                    "  },\n" +
                                                    "  {\n" +
                                                    "    \"name\": \"FOREIGN\",\n" +
                                                    "    \"value\": 4,\n" +
                                                    "    \"persianName\": \"اتباع غیر ایرانی\"\n" +
                                                    "  }\n" +
                                                    "]"
                                    )
                            )
                    )
            }
    )
    @GetMapping("/person-types")
    public ResponseEntity<List<EnumDto>> getPersonTypes() {
        return ResponseEntity.ok(getPersonTypesList());
    }

    private List<EnumDto> getPersonTypesList() {
        return Arrays.stream(PersonType.values())
                .map(type -> new EnumDto(type.name(), type.getValue(), type.getPersianName()))
                .collect(Collectors.toList());
    }

    @Operation(
            summary = "روش تسویه",
            description = "دریافت لیست روش‌های تسویه (setm) - 1=نقدی, 2=نسیه, 3=نقدی/نسیه",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "لیست روش‌های تسویه با موفقیت برگردانده شد",
                            content = @Content(
                                    schema = @Schema(implementation = EnumDto.class),
                                    examples = @ExampleObject(
                                            name = "نمونه پاسخ موفق",
                                            value = "[\n" +
                                                    "  {\n" +
                                                    "    \"name\": \"CASH\",\n" +
                                                    "    \"value\": 1,\n" +
                                                    "    \"persianName\": \"نقدی\"\n" +
                                                    "  },\n" +
                                                    "  {\n" +
                                                    "    \"name\": \"CREDIT\",\n" +
                                                    "    \"value\": 2,\n" +
                                                    "    \"persianName\": \"نسیه\"\n" +
                                                    "  },\n" +
                                                    "  {\n" +
                                                    "    \"name\": \"MIXED\",\n" +
                                                    "    \"value\": 3,\n" +
                                                    "    \"persianName\": \"نقدی/نسیه\"\n" +
                                                    "  }\n" +
                                                    "]"
                                    )
                            )
                    )
            }
    )
    @GetMapping("/settlement-methods")
    public ResponseEntity<List<EnumDto>> getSettlementMethods() {
        return ResponseEntity.ok(getSettlementMethodsList());
    }

    private List<EnumDto> getSettlementMethodsList() {
        return Arrays.stream(SettlementMethod.values())
                .map(method -> new EnumDto(method.name(), method.getValue(), method.getPersianName()))
                .collect(Collectors.toList());
    }

    @Operation(
            summary = "نوع پرواز",
            description = "دریافت لیست انواع پرواز (ft) - 1=داخلی, 2=خارجی",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "لیست انواع پرواز با موفقیت برگردانده شد",
                            content = @Content(
                                    schema = @Schema(implementation = EnumDto.class),
                                    examples = @ExampleObject(
                                            name = "نمونه پاسخ موفق",
                                            value = "[\n" +
                                                    "  {\n" +
                                                    "    \"name\": \"DOMESTIC\",\n" +
                                                    "    \"value\": 1,\n" +
                                                    "    \"persianName\": \"داخلی\"\n" +
                                                    "  },\n" +
                                                    "  {\n" +
                                                    "    \"name\": \"INTERNATIONAL\",\n" +
                                                    "    \"value\": 2,\n" +
                                                    "    \"persianName\": \"خارجی\"\n" +
                                                    "  }\n" +
                                                    "]"
                                    )
                            )
                    )
            }
    )
    @GetMapping("/flight-types")
    public ResponseEntity<List<EnumDto>> getFlightTypes() {
        return ResponseEntity.ok(getFlightTypesList());
    }

    private List<EnumDto> getFlightTypesList() {
        return Arrays.stream(FlightType.values())
                .map(type -> new EnumDto(type.name(), type.getValue(), type.getPersianName()))
                .collect(Collectors.toList());
    }

    @Schema(description = "DTO مقادیر Enum")
    public record EnumDto(
            @Schema(description = "نام Enum به انگلیسی") String name,
            @Schema(description = "مقدار عددی") Integer value,
            @Schema(description = "نام فارسی") String persianName
    ) {}
}


