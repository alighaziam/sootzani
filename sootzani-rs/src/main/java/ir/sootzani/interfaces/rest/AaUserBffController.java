package ir.sootzani.interfaces.rest;

import ir.sootzani.application.SearchResult;
import ir.sootzani.application.dto.FilterCriterionDto;
import ir.sootzani.application.service.UserRoleService;
import ir.sootzani.application.usecase.SearchUsersUseCase;
import ir.sootzani.core.spec.FilterRequest;
import ir.sootzani.interfaces.rest.dto.UserDto;
import ir.sootzani.interfaces.rest.mapper.UserMapper;
import ir.sootzani.interfaces.rest.util.FilterCriteriaConverter;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Session-authenticated backend-for-frontend endpoints for the A&A browser.
 * The existing /api/users endpoints remain stateless and JWT-only.
 */
@RestController
@RequestMapping("/aa/api/users")
@Profile({"aa-oidc", "aa-oidc-test"})
@PreAuthorize("hasAuthority('ADMIN')")
public class AaUserBffController {

    private final SearchUsersUseCase searchUsersUseCase;
    private final UserRoleService userRoleService;
    private final UserMapper userMapper;

    public AaUserBffController(
            SearchUsersUseCase searchUsersUseCase,
            UserRoleService userRoleService,
            UserMapper userMapper) {
        this.searchUsersUseCase = searchUsersUseCase;
        this.userRoleService = userRoleService;
        this.userMapper = userMapper;
    }

    @PostMapping("/search")
    public ResponseEntity<SearchResult<UserDto>> search(
            @RequestBody(required = false) List<FilterRequest> filters,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "size", required = false) Integer size,
            @RequestParam(name = "sortBy", required = false) String sortBy,
            @RequestParam(name = "asc", required = false) Boolean asc) {

        List<FilterCriterionDto> criteria = FilterCriteriaConverter.toCriteria(filters);
        var result = searchUsersUseCase.execute(criteria, page, size, sortBy, asc);
        var users = userMapper.toDtosFromSummary(result.items());
        return ResponseEntity.ok(new SearchResult<>(users, result.total(), result.page(), result.size()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDto> findById(@PathVariable UUID id) {
        var user = userRoleService.findUserById(id).orElseThrow();
        return ResponseEntity.ok(userMapper.toDto(user));
    }
}
