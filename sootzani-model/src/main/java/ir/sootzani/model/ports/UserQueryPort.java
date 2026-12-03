package ir.sootzani.model.ports;

import ir.sootzani.application.dto.FilterCriterionDto;
import ir.sootzani.application.SearchResult;
import ir.sootzani.beans.model.UserSummary;

import java.util.List;

public interface UserQueryPort {
    SearchResult<UserSummary> search(List<FilterCriterionDto> filters, int page, int size, String sortBy, boolean ascending);
}


