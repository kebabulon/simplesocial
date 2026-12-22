package io.github.kebabulon.simplesocial.dto;

import java.util.List;

public record SeriesDetailsResponse(
        SeriesResponse series,
        List<SeriesPostResponse> posts
) {}
