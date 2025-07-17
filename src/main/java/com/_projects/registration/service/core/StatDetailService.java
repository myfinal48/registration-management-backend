package com._projects.registration.service.core;

import com._projects.registration.dto.core.StatDetailDTO;
import com._projects.registration.model.core.Stat;

public interface StatDetailService {
    StatDetailDTO getStatDetailBySessionId(Long sessionId);
    StatDetailDTO convertToDetailDTO(Stat stat);
}