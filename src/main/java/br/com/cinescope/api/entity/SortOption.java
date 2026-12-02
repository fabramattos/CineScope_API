package br.com.cinescope.api.entity;

import br.com.cinescope.api.util.StringUtils;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Optional;

@Getter
@RequiredArgsConstructor
public enum SortOption {

    POPULARIDADE("popularity.desc", "popularity.desc", null, new String[]{"POPULARITY"}),
    NOTA("vote_average.desc", "vote_average.desc", 150, new String[]{"RATING", "VOTE_AVERAGE"}),
    VOTOS("vote_count.desc", "vote_count.desc", null, new String[]{"VOTES", "VOTE_COUNT"}),
    RECENTES("primary_release_date.desc", "first_air_date.desc", 10, new String[]{"RECENT", "RELEASE_DATE"});

    private final String movieSortBy;
    private final String tvSortBy;
    private final Integer minVoteCount;
    private final String[] aliases;

    public static Optional<SortOption> fromParam(String value) {
        String normalized = StringUtils.normalizeText(value);
        return Arrays.stream(values())
                .filter(option -> option.name().equals(normalized)
                        || Arrays.stream(option.aliases).anyMatch(alias -> alias.equals(normalized)))
                .findFirst();
    }
}
