package kr.co.aim.infra.persistence.db2springdatajpa.insert;

public interface H2OrderDJpaRepositoryCustom {
    Long findNextLineId();
    Long findMaxLineId();
}