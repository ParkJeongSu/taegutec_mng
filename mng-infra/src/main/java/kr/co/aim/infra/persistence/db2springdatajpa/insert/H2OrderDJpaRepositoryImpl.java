package kr.co.aim.infra.persistence.db2springdatajpa.insert;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;

@RequiredArgsConstructor
@Profile({"web", "simulator", "scheduler"})
@ConditionalOnProperty(name = "factory.type", havingValue = "insert")
public class H2OrderDJpaRepositoryImpl implements H2OrderDJpaRepositoryCustom {

    private final Db2SequenceProvider db2SequenceProvider;

    @Override
    public Long findNextLineId() {
        return db2SequenceProvider.getNextLineId("H2ORDERD_L");
    }

    @Override
    public Long findMaxLineId() {
        return findNextLineId();
    }
}