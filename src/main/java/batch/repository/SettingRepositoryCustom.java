package batch.repository;


import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import static batch.entity.QSetting.setting;

@Repository
public class SettingRepositoryCustom {

    private final JPAQueryFactory query;

    @Autowired
    public SettingRepositoryCustom(JPAQueryFactory query) {
        this.query = query;
    }

    public String getMMSTime() {
        String time = query.select(setting.settingValue)
                .from(setting)
                .where(setting.settingName.eq("mms_time"))
                .fetchOne();
        return time;
    }

}
