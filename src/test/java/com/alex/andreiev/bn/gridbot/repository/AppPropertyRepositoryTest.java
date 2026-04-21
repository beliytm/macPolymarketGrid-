package com.alex.andreiev.bn.gridbot.repository;

import com.alex.andreiev.bn.gridbot.DataProvider;
import com.alex.andreiev.bn.gridbot.DbTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AppPropertyRepositoryModuleTest extends DbTest {
    @Test
    void findAllConfigurationItems() {
        var expectedList = DataProvider.getAppPropertyList();
        expectedList.forEach(appConfigurationRepository::saveProperty);
        var actualList = appConfigurationRepository.findAllConfigurationItems();
        assertEquals(expectedList.size(), actualList.size());
        assertEquals(expectedList.get(0).getPropertyName(), actualList.get(0).getPropertyName());
        assertEquals(expectedList.get(1).getPropertyName(), actualList.get(1).getPropertyName());
    }
}