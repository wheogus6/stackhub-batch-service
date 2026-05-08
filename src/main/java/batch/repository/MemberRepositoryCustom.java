package batch.repository;

import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import batch.dto.FileDto;
import batch.dto.MemberDto;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.stereotype.Repository;

import java.util.List;


import static batch.entity.QMember.member;
import static batch.entity.QPartner.partner;
import static batch.entity.QMemberPhoto.memberPhoto;

@Repository
public class MemberRepositoryCustom {

    private final JPAQueryFactory query;

    @Autowired
    public MemberRepositoryCustom(JPAQueryFactory query) {
        this.query = query;
    }


    public List<MemberDto> findUploadMember() {
        List<MemberDto> list = query.select(Projections.bean(MemberDto.class, member.status,
                        member.ucode,
                        member.memorialCode,
                        member.ptLinkCode,
                        member.uname,
                        member.mobileNo,
                        member.petName,
                        partner.ptName))
                .from(member)
                .join(partner)
                .on(partner.ptLinkCode.eq(member.ptLinkCode))
                .where(member.status.in("00", "98"),
                        member.petName.isNotNull())
                .fetch();

        return list;
    }


    public List<FileDto> findRenderPhoto(String memorialCode) {
        List<FileDto> list = query.select(Projections.bean(FileDto.class,
                        memberPhoto.fileDir,
                        memberPhoto.fileId))
                .from(memberPhoto)
                .where(memberPhoto.memorialCode.eq(memorialCode),
                        memberPhoto.type.eq("render"),
                        memberPhoto.fileId.ne("m01"))
                .fetch();
        return list;
    }

    public void updateViedo(MemberDto dto) {
        query.update(member)
                .set(member.videoUrl, dto.getVideoUrl())
                .set(member.status, "10")
                .set(member.expDate, dto.getExpDate())
                .set(member.funeralUrl, dto.getFuneralUrl())
                .set(member.limitDate, dto.getLimitDate())
                .where(member.memorialCode.eq(dto.getMemorialCode()),
                        member.ptLinkCode.eq(dto.getPtLinkCode()))
                .execute();
    }


    public void afterEffectErr(MemberDto dto) {
        query.update(member)
                .set(member.status, "98")
                .where(member.ucode.eq(dto.getUcode()),
                        member.ptLinkCode.eq(dto.getPtLinkCode()))
                .execute();
    }


    public void updateRenderSttus(MemberDto dto) {
        query.update(member)
                .set(member.status, "99")
                .where(member.ucode.eq(dto.getUcode()),
                        member.ptLinkCode.eq(dto.getPtLinkCode()))
                .execute();
    }


}
