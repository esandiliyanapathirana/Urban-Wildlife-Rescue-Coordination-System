package service;

import model.RescueIncident;
import model.RescueTeam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

//Finds the rescue teams that are suitable for an incident.
public class TeamMatcher {

    //Suitable = right animal type + required skill + required equipment + available.
    public boolean isSuitable(RescueTeam team, RescueIncident incident) {
        return team.canHandle(incident.getAnimal().getType())
                && team.hasSkill(incident.getAnimal().getRequiredSkill())
                && team.hasAllEquipment(incident.getRequiredEquipment())
                && team.isAvailable();
    }

    // Returns suitable teams, the team with the lowest workload first.
    public List<RescueTeam> findSuitableTeams(RescueIncident incident, List<RescueTeam> teams) {
        List<RescueTeam> result = new ArrayList<>();
        for (RescueTeam team : teams) {
            if (isSuitable(team, incident)) {
                result.add(team);
            }
        }
        result.sort(Comparator.comparingInt(RescueTeam::getCurrentIncidents));
        return result;
    }
}