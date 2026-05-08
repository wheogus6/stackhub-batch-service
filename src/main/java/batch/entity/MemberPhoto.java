package batch.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class MemberPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    private Long id;

    @Column(name = "memorial_code")
    private String memorialCode;

    @Column(name = "file_dir")
    private String fileDir;

    @Column(name = "reg_date")
    private LocalDateTime regDate;

    @Column(name = "file_id")
    private String fileId;

    @Column(name = "type")
    private String type;

    @Column(name = "upd_date")
    private LocalDateTime updDate;

}
