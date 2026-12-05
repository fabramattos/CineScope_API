package br.com.cinescope.api.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class StreamingSeriesId implements Serializable {

    @Column(name = "platform_id", nullable = false)
    private Short platformId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "region", length = 2, nullable = false)
    private String region;

    @Column(name = "series_id", nullable = false)
    private Long seriesId;
}
