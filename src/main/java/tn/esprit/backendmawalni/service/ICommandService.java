package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.CommandDTO;
import tn.esprit.backendmawalni.dto.DiscountResponseDTO;

import java.util.List;
import java.util.Map;

public interface ICommandService {

    CommandDTO createCommand(CommandDTO dto);
    CommandDTO getCommandById(Long id);
    List<CommandDTO> getAllCommands();
    CommandDTO updateCommand(Long id, CommandDTO dto);
    void deleteCommand(Long id);
    CommandDTO getDiscountInfo(Long id);

    List<DiscountResponseDTO> getDiscountOptions(Long commandId);
    CommandDTO applyDiscount(Long commandId, String option);
}
