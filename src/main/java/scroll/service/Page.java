package scroll.service;

import java.util.List;

public record Page<T>(List<T> content, int page, int size, int totalElements, int totalPages) {}
