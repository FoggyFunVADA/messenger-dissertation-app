package com.messenger.app.contact.dto;

import com.messenger.app.common.enums.ContactStatus;
import com.messenger.app.user.dto.UserDto;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class ContactDto {
    private String id;
    private ContactStatus status;
    private String direction;
    private Instant createdAt;
    private UserDto contact;
}
