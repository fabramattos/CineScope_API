package br.com.cinescope.api.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SortOption {

    POPULARIDADE("popularity.desc", "popularity.desc", null),
    NOTA("vote_average.desc", "vote_average.desc", 150),
    VOTOS("vote_count.desc", "vote_count.desc", null),
    RECENTES("primary_release_date.desc", "first_air_date.desc", null);

    private final String movieSortBy;
    private final String tvSortBy;
    private final Integer minVoteCount;
}
