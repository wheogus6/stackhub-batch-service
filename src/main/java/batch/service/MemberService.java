package batch.service;


import batch.dto.MemberDto;
import batch.repository.MemberRepositoryCustom;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MemberService {

    @Autowired
    MemberRepositoryCustom memberRepositoryCustom;

    @Transactional
    public void updateRenderSttus(List<MemberDto> list) {
        for (MemberDto memberDto : list) {
            //TODO: 우선 99로 상태값 변경
            memberRepositoryCustom.updateRenderSttus(memberDto);
        }
    }

    @Transactional
    public void updateViedo(MemberDto dto) {
        memberRepositoryCustom.updateViedo(dto);
    }


    @Transactional
    public void afterEffectErr(MemberDto dto) {
        memberRepositoryCustom.afterEffectErr(dto);
    }


}
