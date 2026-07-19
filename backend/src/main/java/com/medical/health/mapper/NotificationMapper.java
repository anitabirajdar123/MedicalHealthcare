package com.medical.health.mapper;

import com.medical.health.dto.NotificationResponse;
import com.medical.health.dto.NotificationTemplateResponse;
import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationTemplate;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    @Mapping(target = "hospitalId", source = "hospital.id")
    NotificationResponse toResponse(Notification notification);

    /** {@code variables} is derived from the template text by the service, not mapped. */
    @Mapping(target = "hospitalId", source = "hospital.id")
    @Mapping(target = "variables", ignore = true)
    NotificationTemplateResponse toTemplateResponse(NotificationTemplate template);
}
