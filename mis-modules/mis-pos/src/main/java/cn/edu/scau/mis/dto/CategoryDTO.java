package cn.edu.scau.mis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryDTO {

    private Long id;

    @NotBlank(message = "分类编码不能为空")
    @Size(max = 32, message = "分类编码长度不能超过32")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "分类编码只能包含字母、数字、下划线、短横线")
    private String code;

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 64, message = "分类名称长度不能超过64")
    private String name;

    @Size(max = 255, message = "描述长度不能超过255")
    private String description;

    private Integer sortOrder;

    private Integer status;
}