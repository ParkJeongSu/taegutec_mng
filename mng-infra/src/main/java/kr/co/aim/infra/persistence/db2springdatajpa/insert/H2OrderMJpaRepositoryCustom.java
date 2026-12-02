package kr.co.aim.infra.persistence.db2springdatajpa.insert;

public interface H2OrderMJpaRepositoryCustom {
    Long findMaxOrderId();
    Long findNextLineId();
    Long findMaxLineId();
}