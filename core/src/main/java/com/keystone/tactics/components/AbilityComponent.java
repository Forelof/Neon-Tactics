package com.keystone.tactics.components;

import com.badlogic.ashley.core.Component;
import com.keystone.tactics.interfaces.Ability;
import java.util.ArrayList;
import java.util.List;

public class AbilityComponent implements Component {
    public List<Ability> abilities = new ArrayList<>();
}
