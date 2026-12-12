package com.auction.controller;

import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.xml.bind.JAXBException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import com.auction.model.Auction;
import com.auction.model.Player;
import com.auction.model.Team;
import com.auction.service.AuctionService;
import com.auction.util.AuctionUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.auction.util.AuctionFunctions;

@Controller
public class IndexController 
{
	@Autowired
	AuctionService auctionService;

	public static String expiry_date = "2026-12-31";
	public static String current_date = "";
	public static String error_message = "";
	public static String plyrid = "", plyrnumber = "", plyrFullName = "", plyrTickerName = "", plyrDev = "", plyrMember = "",
		plyrPhotoName = "", plyrNationality = "", plyrBasePrice = ""; 
	public static Auction session_auction;
	public static String session_selected_broadcaster;
	public static boolean is_this_updating = false;
	public static ObjectMapper objectMapper = new ObjectMapper();
	List<Player> allPlayer = new ArrayList<Player>();
	List<Team> allTeam = new ArrayList<Team>();
	
	@RequestMapping(value = {"/","/initialise"}, method={RequestMethod.GET,RequestMethod.POST}) 
	public String initialisePage(ModelMap model) throws JAXBException, IOException, ParseException 
	{
		if(current_date == null || current_date.isEmpty()) {
			current_date = AuctionFunctions.getOnlineCurrentDate();
		}
		
		allPlayer = auctionService.getAllPlayer();
		allTeam = auctionService.getTeams();
		return "initialise";
	}
	@RequestMapping(value = {"/auction"}, method={RequestMethod.GET,RequestMethod.POST}) 
	public String auctionPage(ModelMap model,
			@RequestParam(value = "selectedBroadcaster", required = false, defaultValue = "") String selectedBroadcaster)
					throws Exception 
	{
		if(current_date == null || current_date.isEmpty()) {
			current_date = AuctionFunctions.getOnlineCurrentDate();
		}
		if(current_date == null || current_date.isEmpty()) {
			model.addAttribute("error_message","You must be connected to the internet online");
			return "error";
		} else if(new SimpleDateFormat("yyyy-MM-dd").parse(expiry_date).before(new SimpleDateFormat("yyyy-MM-dd").parse(current_date))) {
			model.addAttribute("error_message","This software has expired");
			return "error";
		}else {
			session_selected_broadcaster = selectedBroadcaster;
			if(new File(AuctionUtil.AUCTION_DIRECTORY + AuctionUtil.AUCTION_JSON).exists()) {
				session_auction = new ObjectMapper().readValue(new File(AuctionUtil.AUCTION_DIRECTORY + 
						AuctionUtil.AUCTION_JSON), Auction.class);
			}else {
				session_auction = new Auction();
				new File(AuctionUtil.AUCTION_DIRECTORY + AuctionUtil.AUCTION_JSON).createNewFile();
				new ObjectMapper().writeValue(new File(AuctionUtil.AUCTION_DIRECTORY + AuctionUtil.AUCTION_JSON), session_auction);
			}
			
			if(new File(AuctionUtil.AUCTION_DIRECTORY + AuctionUtil.AUCTION_JSON).exists()) {
				session_auction = new ObjectMapper().readValue(new File(AuctionUtil.AUCTION_DIRECTORY + 
						AuctionUtil.AUCTION_JSON), Auction.class);
				session_auction = AuctionFunctions.populateMatchVariables(session_auction, allPlayer, allTeam);
				session_auction.setTeamZoneList(AuctionFunctions.PlayerCountPerTeamZoneWise(session_auction.getTeam(), 
						session_auction.getPlayers(), session_auction.getPlayersList(),session_selected_broadcaster.toUpperCase()));

			}

			model.addAttribute("session_selected_broadcaster", session_selected_broadcaster);
			return "auction";
		}
	}
	
	@RequestMapping(value = {"/processAuctionProcedures.html"}, method={RequestMethod.GET,RequestMethod.POST})    
	public @ResponseBody String processAuctionProcedures(
			@RequestParam(value = "whatToProcess", required = false, defaultValue = "") String whatToProcess,
			@RequestParam(value = "valueToProcess", required = false, defaultValue = "") String valueToProcess)
					throws Exception
	{	
		switch (whatToProcess.toUpperCase()) {
		case AuctionUtil.SELECT_PLAYER: case AuctionUtil.PLAYER_SOLD: case AuctionUtil.PLAYER_UNSOLD: case AuctionUtil.PLAYER_REAUCTION:
		case AuctionUtil.UNDO_PLAYERS: case AuctionUtil.PLAYER_OVERWRITE: case AuctionUtil.PLAYER_RTM: case "PLAYER_RETAIN": case "PLAYER_SIGNED":
			switch(whatToProcess.toUpperCase()) {
			case AuctionUtil.SELECT_PLAYER:
				switch(session_selected_broadcaster.toUpperCase()) {
				case "WPL":

				    if (session_auction.getPlayers() == null || session_auction.getPlayers().size() <= 0) {
				        session_auction.setPlayers(new ArrayList<Player>());
				    }

				    // Split main values
				    String[] parts = valueToProcess.split(",");

				    // 0 → "12|45"
				    String[] playerIds = parts[0].split("\\|");

				    // 1 → "MALE"
				    String gender = parts[1];

				    // 2 → "GRADE A | PAIR-1"
				    String[] pairParts = parts[2].split("\\|");
				    String category = pairParts[0].trim();   // "GRADE A"
				    String pair = pairParts[1].trim();       // "PAIR-1"

				    // 3 → "300"
				    int price = Integer.valueOf(parts[3] + "000");

				    plyrid = ""; plyrnumber = ""; plyrFullName = ""; plyrTickerName = ""; plyrPhotoName = ""; plyrNationality = ""; plyrDev = ""; plyrMember = "";
				    for (String pid : playerIds) {
				        int playerId = Integer.valueOf(pid);
				        // Remove if already exists
				        session_auction.getPlayers()
				            .removeIf(plyr -> plyr.getPlayerId() == playerId);
				        // Fetch player
				        Player ply = auctionService.getAllPlayer().get(playerId - 1);
				        
				        plyrBasePrice = String.valueOf(ply.getBasePrice());
				        plyrDev = String.valueOf(ply.getDevelopment());
				        plyrMember = String.valueOf(ply.getMembers());
				        
				        
				        if(plyrid.equalsIgnoreCase("") && plyrid.isEmpty()) {
				        	plyrid = String.valueOf(ply.getPlayerId());
				        }
				        else {
				        	plyrid = plyrid + "," + String.valueOf(ply.getPlayerId());
				        }
				        if(plyrnumber.equalsIgnoreCase("") && plyrnumber.isEmpty()) {
				        	plyrnumber = String.valueOf(ply.getPlayerNumber());
				        }
				        else {
				        	plyrnumber = plyrnumber + "," + String.valueOf(ply.getPlayerNumber());
				        }
				        
				        if(plyrFullName.equalsIgnoreCase("") && plyrFullName.isEmpty()) {
				        	plyrFullName = String.valueOf(ply.getFull_name());
				        }
				        else {
				        	plyrFullName = plyrFullName + "," + String.valueOf(ply.getFull_name());
				        }
				        
				        if(plyrTickerName.equalsIgnoreCase("") && plyrTickerName.isEmpty()) {
				        	plyrTickerName = String.valueOf(ply.getTicker_name());
				        }
				        else {
				        	plyrTickerName = plyrTickerName + "," + String.valueOf(ply.getTicker_name());
				        }
				        
				        if(plyrPhotoName.equalsIgnoreCase("") && plyrPhotoName.isEmpty()) {
				        	plyrPhotoName = String.valueOf(ply.getPhotoName());
				        }
				        else {
				        	plyrPhotoName = plyrPhotoName + "," + String.valueOf(ply.getPhotoName());
				        }
				        
				        if(plyrNationality.equalsIgnoreCase("") && plyrNationality.isEmpty()) {
				        	plyrNationality = String.valueOf(ply.getNationality());
				        }
				        else {
				        	plyrNationality = plyrNationality + "," + String.valueOf(ply.getNationality());
				        }
				    }
				 // Add player
				    session_auction.getPlayers().add(new Player(0, plyrnumber, plyrFullName, null, null, plyrTickerName, null, null, null, null, pair, null, null, null,
				    		null, null, category, plyrNationality, plyrBasePrice, plyrPhotoName, null, null, gender, null, null, null, "", "", 0, null, null, null, null, null, null, null,
				    		null, null, null, null, null, "", 0, price, AuctionUtil.BID, plyrid, "", "", null));

				    break;
				default:
					if(session_auction.getPlayers() == null || session_auction.getPlayers().size() <= 0)
						session_auction.setPlayers(new ArrayList<Player>());
					
					session_auction.getPlayers().removeIf(plyr -> plyr.getPlayerId() == Integer.valueOf(valueToProcess.split(",")[0]));
					
					Player ply = allPlayer.get(Integer.valueOf(valueToProcess.split(",")[0])-1);
					
					
					session_auction.getPlayers().add(new Player( ply.getPlayerId(), ply.getPlayerNumber(), ply.getFull_name(), ply.getFirstname(), ply.getSurname(), ply.getTicker_name(),
							ply.getIconic(), ply.getDob(), ply.getPlayer_position(), ply.getRank(), ply.getPair(), ply.getU19(), ply.getRole(), ply.getAge(), ply.getHeight(), ply.getWeight(), ply.getCategory(), 
							ply.getNationality(), ply.getBasePrice(), ply.getPhotoName(), ply.getBatsmanStyle(), ply.getBowlerStyle(), ply.getGender(), ply.getLastYearTeam(), ply.getLastYearPrice(),
							ply.getOverseasPlayer(), ply.getMembers(), ply.getDevelopment(), ply.getPlayerApiID(), ply.getInDraft(), ply.getRelligationCategory(), ply.getIconinc(), ply.getLastYearCategory(), 
							ply.getSetNo(), ply.getCurrentYearSet(), ply.getStateAssociation(), ply.getTestCaps(), ply.getOdiCaps(), ply.getT20Caps(), ply.getIpl(), ply.getCapUncap(),
							ply.getDraft(), 0, Integer.valueOf(valueToProcess.split(",")[1] + "00000"), AuctionUtil.BID, "", "", "", null));
					session_auction.setPlayersList(allPlayer);
					break;
				}
				break;
			
			case AuctionUtil.PLAYER_SOLD: case AuctionUtil.PLAYER_RTM: case "PLAYER_RETAIN": case "PLAYER_SIGNED":
				if(session_auction.getPlayers() != null && session_auction.getPlayers().size() > 0) {
					session_auction.getPlayers().get(session_auction.getPlayers().size() - 1).setTeamId(Integer.valueOf(valueToProcess.split(",")[1]));
					session_auction.getPlayers().get(session_auction.getPlayers().size() - 1).setSoldForPoints(Integer.valueOf(valueToProcess.split(",")[2] + "00000"));
					switch(whatToProcess.toUpperCase()) {
					case AuctionUtil.PLAYER_SOLD:
						session_auction.getPlayers().get(session_auction.getPlayers().size() - 1).setSoldOrUnsold(AuctionUtil.SOLD);
						break;
					case AuctionUtil.PLAYER_RTM:
						session_auction.getPlayers().get(session_auction.getPlayers().size() - 1).setSoldOrUnsold(AuctionUtil.RTM);
						break;
					case "PLAYER_RETAIN":
						session_auction.getPlayers().get(session_auction.getPlayers().size() - 1).setSoldOrUnsold("RETAIN");
						break;
					case "PLAYER_SIGNED":
						session_auction.getPlayers().get(session_auction.getPlayers().size() - 1).setSoldOrUnsold("SIGNED");
						break;
					}
				}
				break;
			case AuctionUtil.PLAYER_UNSOLD:
				if(valueToProcess.contains("Draft")) {
					session_auction.getPlayers().get(session_auction.getPlayers().size() - 1).setDraft(AuctionUtil.YES);
				}
				if(session_auction.getPlayers() != null && session_auction.getPlayers().size() > 0) {
					session_auction.getPlayers().get(session_auction.getPlayers().size() - 1).setSoldOrUnsold(AuctionUtil.UNSOLD);
				}
				break;
			case AuctionUtil.PLAYER_REAUCTION:
			    String[] selectedIds = valueToProcess.split(",");
			    if (session_auction.getPlayers() != null && session_auction.getPlayers().size() > 0) {
			        ArrayList<Player> reAuctionPlayers = new ArrayList<>();
			        ArrayList<Player> playersToRemove = new ArrayList<>();
			        for (String selectedId : selectedIds) {
			            for (Player plyr : session_auction.getPlayers()) {
			                boolean isMatch = false;
			                // WPL case
			                if (plyr.getPlayersId() != null && plyr.getPlayersId().equalsIgnoreCase(selectedId)) {
			                    isMatch = true;
			                }
			                else if (plyr.getPlayerId() == Integer.parseInt(selectedId)) {
			                    isMatch = true;
			                }
			                if (isMatch && AuctionUtil.UNSOLD.equalsIgnoreCase(plyr.getSoldOrUnsold())) {

			                    playersToRemove.add(plyr);   // mark for removal
			                    reAuctionPlayers.add(plyr); // store for re-auction
			                }
			            }
			        }
			        //remove from current auction
			        session_auction.getPlayers().removeAll(playersToRemove);
			        if (session_auction.getPlayersList() == null) {
			            session_auction.setPlayersList(new ArrayList<>());
			        }

			        for (Player plyr : reAuctionPlayers) {
			            boolean playerExists = false;
			            playerExists = session_auction.getPlayersList().stream()
			                    .anyMatch(player -> player.getPlayerId() == plyr.getPlayerId());

			            if (playerExists) {
			            	session_auction.getPlayersList().stream().filter(existingPlayer -> existingPlayer.getPlayerId() == plyr.getPlayerId())
			                .findFirst().ifPresent(existingPlayer -> {
			                    if ("ELITE".equalsIgnoreCase(plyr.getCategory())) {
			                        existingPlayer.setCategory("PRO");
			                        existingPlayer.setBasePrice("500");
			                    }
			                    existingPlayer.setSoldOrUnsold("");
			                    existingPlayer.setTeamId(0);
			                    existingPlayer.setSoldForPoints(0);
			                });
			                // Player already exists - do nothing
			            } else {
			                // Player does not exist - add to auction list
			                session_auction.getPlayersList().add(plyr);
			            }
			        }
			        // reset and add back to auction pool
			        for (Player plyr : reAuctionPlayers) {
			        	if("ELITE".equalsIgnoreCase(plyr.getCategory())) {
			        		 plyr.setCategory("PRO");
			        		 plyr.setBasePrice("500");
			        	}
			        	 plyr.setSoldOrUnsold("");
				         plyr.setTeamId(0);
				         plyr.setSoldForPoints(0);
			        }
			    }
			    break;
				
			case AuctionUtil.UNDO_PLAYERS:
				if(session_auction.getPlayers() != null && session_auction.getPlayers().size() > 0) {
					Player removed = session_auction.getPlayers().remove(session_auction.getPlayers().size() - 1);

					Set<Integer> undoIds = new HashSet<Integer>();
					if (removed.getPlayersId() != null && !removed.getPlayersId().trim().isEmpty()) {
						for (String id : removed.getPlayersId().split(",")) {
							undoIds.add(Integer.valueOf(id.trim()));
						}
					} else {
						undoIds.add(removed.getPlayerId());
					}
					resetPlayersInList(session_auction.getPlayersList(), undoIds);
					resetPlayersInList(allPlayer, undoIds);
				}
				break;
			
			case AuctionUtil.PLAYER_OVERWRITE:
				switch (session_selected_broadcaster.toUpperCase()) {
				case "WPL":
					if(session_auction.getPlayers() != null && session_auction.getPlayers().size() > 0) {
						for(Player plyr : session_auction.getPlayers()) {
							if(plyr.getPlayersId().equalsIgnoreCase(valueToProcess.split(",")[0] + "," + valueToProcess.split(",")[1])){
								plyr.setTeamId(Integer.valueOf(valueToProcess.split(",")[2]));
								plyr.setSoldOrUnsold(valueToProcess.split(",")[3]);
								plyr.setSoldForPoints(Integer.valueOf(valueToProcess.split(",")[4]));
							}
						}
					}
					break;

				default:
					if(session_auction.getPlayers() != null && session_auction.getPlayers().size() > 0) {
						for(Player plyr : session_auction.getPlayers()) {
							if(plyr.getPlayerId() == Integer.valueOf(valueToProcess.split(",")[0])){
								plyr.setTeamId(Integer.valueOf(valueToProcess.split(",")[1]));
								plyr.setSoldOrUnsold(valueToProcess.split(",")[2]);
								plyr.setSoldForPoints(Integer.valueOf(valueToProcess.split(",")[3]));
							}
						}
					}
					break;
				}
				
				break;
			}
			new ObjectMapper().writeValue(new File(AuctionUtil.AUCTION_DIRECTORY + AuctionUtil.AUCTION_JSON), 
					session_auction);
			session_auction = AuctionFunctions.populateMatchVariables(session_auction, allPlayer, allTeam);
			session_auction.setTeamZoneList(AuctionFunctions.PlayerCountPerTeamZoneWise(session_auction.getTeam(), 
					session_auction.getPlayers(), session_auction.getPlayersList(),session_selected_broadcaster.toUpperCase()));
			
			return objectMapper.writeValueAsString(session_auction);
			
		case "REFRESH_DATABASE": 
			allPlayer = auctionService.getAllPlayer();
			allTeam   = auctionService.getTeams();

			session_auction.setPlayersList(allPlayer);
			session_auction.setTeam(allTeam);

			new ObjectMapper().writeValue(new File(AuctionUtil.AUCTION_DIRECTORY + AuctionUtil.AUCTION_JSON), session_auction);
			session_auction = AuctionFunctions.populateMatchVariables(session_auction, allPlayer, allTeam);
			session_auction.setTeamZoneList(AuctionFunctions.PlayerCountPerTeamZoneWise(session_auction.getTeam(),
					session_auction.getPlayers(), session_auction.getPlayersList(), session_selected_broadcaster.toUpperCase()));
			return objectMapper.writeValueAsString(session_auction);
		
		case AuctionUtil.LOAD_MATCH: 
			if(new File(AuctionUtil.AUCTION_DIRECTORY + AuctionUtil.AUCTION_JSON).exists()) {
				session_auction = new ObjectMapper().readValue(new File(AuctionUtil.AUCTION_DIRECTORY + 
						AuctionUtil.AUCTION_JSON), Auction.class);
				session_auction = AuctionFunctions.populateMatchVariables(session_auction, allPlayer, allTeam);

			}else {
				session_auction = AuctionFunctions.populateMatchVariables(session_auction, allPlayer, allTeam);

				new ObjectMapper().writeValue(new File(AuctionUtil.AUCTION_DIRECTORY + AuctionUtil.AUCTION_JSON), 
						session_auction);
			}
			session_auction.setTeamZoneList(AuctionFunctions.PlayerCountPerTeamZoneWise(session_auction.getTeam(), 
					session_auction.getPlayers(), session_auction.getPlayersList(),session_selected_broadcaster.toUpperCase()));
			return objectMapper.writeValueAsString(session_auction);
			
		default:
			return objectMapper.writeValueAsString(session_auction);
			
			
		}
	}
	private void resetPlayersInList(List<Player> list, Set<Integer> ids) {
		if (list == null) return;
		for (Player p : list) {
			if (ids.contains(p.getPlayerId())) {
				p.setSoldOrUnsold("");
				p.setTeamId(0);
				p.setSoldForPoints(0);
			}
		}
	}
}