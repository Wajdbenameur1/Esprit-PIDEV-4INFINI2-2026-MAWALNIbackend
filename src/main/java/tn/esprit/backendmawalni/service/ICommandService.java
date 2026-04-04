package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.CommandDTO;
import java.util.List;

public interface ICommandService {

    CommandDTO createCommand(CommandDTO dto);
    CommandDTO getCommandById(Long id);
    List<CommandDTO> getAllCommands();
    CommandDTO updateCommand(Long id, CommandDTO dto);
    void deleteCommand(Long id);
    CommandDTO getDiscountInfo(Long id);
}