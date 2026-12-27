package com.hrm.api.biometrics.integration;

import com.hrm.api.biometrics.domain.BiometricEnums.BiometricProviderType;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Provider strategies by type; a type without a registered adapter is reported as unavailable. */
@Component
public class BiometricProviderRegistry {

    private final Map<BiometricProviderType, BiometricProviderAdapter> adapters = new EnumMap<>(BiometricProviderType.class);

    public BiometricProviderRegistry(List<BiometricProviderAdapter> adapterList) {
        for (BiometricProviderAdapter adapter : adapterList) {
            adapters.put(adapter.providerType(), adapter);
        }
    }

    public Optional<BiometricProviderAdapter> resolve(BiometricProviderType type) {
        return Optional.ofNullable(adapters.get(type));
    }

    public boolean isAvailable(BiometricProviderType type) {
        return adapters.containsKey(type);
    }
}
