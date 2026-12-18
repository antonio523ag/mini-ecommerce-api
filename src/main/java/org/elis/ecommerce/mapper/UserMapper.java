package org.elis.ecommerce.mapper;

import org.elis.ecommerce.dto.auth.UserResponse;
import org.elis.ecommerce.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/** La password non e' presente in UserResponse: non puo' mai uscire dall'API. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserMapper {

    UserResponse toResponse(User user);
}
