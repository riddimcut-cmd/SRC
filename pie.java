/*     */ package pie;
/*     */ import it.gotoandplay.smartfoxserver.SmartFoxServer;
/*     */ import it.gotoandplay.smartfoxserver.data.Room;
/*     */ import it.gotoandplay.smartfoxserver.data.User;
/*     */ import it.gotoandplay.smartfoxserver.events.InternalEventObject;
/*     */ import it.gotoandplay.smartfoxserver.extensions.AbstractExtension;
/*     */ import it.gotoandplay.smartfoxserver.extensions.ExtensionHelper;
/*     */ import java.io.IOException;
/*     */ import java.nio.channels.SocketChannel;
/*     */ import java.util.Arrays;
/*     */ import java.util.HashMap;
/*     */ import java.util.logging.Handler;
/*     */ import javax.swing.UIManager;
/*     */ import javax.swing.UnsupportedLookAndFeelException;
/*     */ import net.sf.json.JSONObject;
/*     */ import pie.config.ConfigData;
/*     */ import pie.console.Console;
/*     */ import pie.dispatcher.IRequest;
/*     */ import pie.dispatcher.RequestException;
/*     */ import pie.log.SimpleLogFormat;
/*     */ import pie.ui.UserInterface;
/*     */ import pie.world.World;
/*     */ 
/*     */ public class pie extends AbstractExtension {
/*  25 */   private final List<String> allowedRequestsForBannedUsers = Arrays.asList(new String[] { "mv", "firstJoin", "afk", "isModerator", "retrieveInventory", "moveToCell", "retrieveUserData", "retrieveUserDatas", "emotea" });
/*  26 */   private final Map<String, String> requests = new HashMap<>();
/*     */   private ExtensionHelper helper;
/*     */   private Console console;
/*     */   private World world;
/*     */   public UserInterface ui;
/*  31 */   private HashMap<String, Long> IPList = new HashMap<>();
/*  32 */   private HashMap<String, Integer> IPCounter = new HashMap<>();
/*     */ 
/*     */   
/*     */   public pie() {
/*  36 */     Handler[] handlers = SmartFoxServer.log.getHandlers();
/*  37 */     Handler[] arr$ = handlers;
/*  38 */     int len$ = handlers.length;
/*     */     
/*  40 */     for (int i$ = 0; i$ < len$; i$++) {
/*  41 */       Handler handler = arr$[i$];
/*  42 */       handler.setFormatter((Formatter)new SimpleLogFormat());
/*     */     } 
/*     */     
/*  45 */     this.console = new Console();
/*     */   }
/*     */   
/*     */   public void init() {
/*  49 */     this.requests.putAll(ConfigData.REQUESTS);
/*  50 */     this.helper = ExtensionHelper.instance();
/*  51 */     this.world = new World(this, this.helper.getZone(getOwnerZone()));
/*  52 */     this.console.setWorld(this.world);
/*  53 */     this.console.setHelper(this.helper);
/*  54 */     if (ConfigData.SERVER_INTERFACE) {
/*     */       
/*  56 */       try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
/*  57 */         this.ui = new UserInterface(this.world);
/*  58 */         this.world.ui = this.ui; }
/*  59 */       catch (UnsupportedLookAndFeelException unsupportedLookAndFeelException) {  }
/*  60 */       catch (ClassNotFoundException classNotFoundException) {  }
/*  61 */       catch (InstantiationException instantiationException) {  }
/*  62 */       catch (IllegalAccessException illegalAccessException) {  }
/*  63 */       catch (IOException iOException) {}
/*     */       
/*  65 */       EventQueue.invokeLater(new Runnable()
/*     */           {
/*     */             public void run() {
/*  68 */               pie.this.ui.setVisible(true);
/*     */             }
/*     */           });
/*     */     } 
/*  72 */     this.world.db.getJdbc().run("UPDATE servers SET Online = 1, Count = 0 WHERE Name = ?", new Object[] { ConfigData.SERVER_NAME });
/*  73 */     this.world.db.getJdbc().run("UPDATE users SET CurrentServer = 'Offline', Token = ''", new Object[0]);
/*     */   }
/*     */   
/*     */   public void handleRequest(String cmd, ActionscriptObject ao, User user, int fromRoom) {
/*  77 */     throw new UnsupportedOperationException("ActionScriptObject requests are not supported.");
/*     */   }
/*     */   
/*     */   private boolean isRequestFiltered(User user, String request) {
/*  81 */     boolean filtered = false;
/*  82 */     long lastRequestTime = ((Long)user.properties.get("requestlastmili")).longValue() + ConfigData.ANTI_REQUESTFLOOD_MIN_MSG_TIME;
/*  83 */     int requestCounter = ((Integer)user.properties.get("requestcounter")).intValue();
/*  84 */     int requestWarningsCounter = ((Integer)user.properties.get("requestwarncounter")).intValue();
/*  85 */     int repeatedRequestCounter = ((Integer)user.properties.get("requestrepeatedcounter")).intValue();
/*  86 */     String lastRequest = (String)user.properties.get("requestlast");
/*  87 */     if (!user.isBeingKicked) {
/*     */       
/*  89 */       if (lastRequestTime > System.currentTimeMillis()) {
/*  90 */         if (!ConfigData.ANTI_REQUESTFLOOD_GUARDED.contains(request)) {
/*  91 */           requestCounter++;
/*  92 */           user.properties.put("requestcounter", Integer.valueOf(requestCounter));
/*  93 */           if (requestCounter >= ConfigData.ANTI_REQUESTFLOOD_TOLERANCE) {
/*  94 */             this.world.send(new String[] { "warning", "Action taken too quickly, try again in a moment." }, user);
/*     */             
/*  96 */             requestWarningsCounter++;
/*  97 */             byte var10 = 0;
/*  98 */             user.properties.put("requestwarncounter", Integer.valueOf(requestWarningsCounter));
/*  99 */             user.properties.put("requestcounter", Integer.valueOf(var10));
/* 100 */             filtered = true;
/*     */           } 
/*     */         } 
/*     */       } else {
/* 104 */         byte var10 = 0;
/* 105 */         user.properties.put("requestcounter", Integer.valueOf(var10));
/*     */       } 
/*     */       
/* 108 */       if (ConfigData.ANTI_REQUESTFLOOD_REPEAT_ENABLED)
/*     */       {
/* 110 */         if (request.equals(lastRequest) && !ConfigData.ANTI_REQUESTFLOOD_GUARDED.contains(request)) {
/* 111 */           repeatedRequestCounter++;
/* 112 */           user.properties.put("requestrepeatedcounter", Integer.valueOf(repeatedRequestCounter));
/* 113 */           if (repeatedRequestCounter >= ConfigData.ANTI_REQUESTFLOOD_MAX_REPEATED) {
/* 114 */             requestWarningsCounter++;
/* 115 */             byte var11 = 0;
/* 116 */             user.properties.put("requestwarncounter", Integer.valueOf(requestWarningsCounter));
/* 117 */             user.properties.put("requestrepeatedcounter", Integer.valueOf(var11));
/* 118 */             filtered = true;
/*     */           } 
/*     */         } else {
/* 121 */           byte var11 = 0;
/* 122 */           user.properties.put("requestrepeatedcounter", Integer.valueOf(var11));
/* 123 */           user.properties.put("requestlast", request);
/*     */         } 
/*     */       }
/*     */       
/* 127 */       if (requestWarningsCounter >= ConfigData.ANTI_REQUESTFLOOD_WARNINGS) {
/* 128 */         filtered = true;
/* 129 */         SmartFoxServer.log.warning("Too many requests for user:  " + user.properties.get("username"));
/* 130 */         user.isBeingKicked = true;
/* 131 */         SmartFoxServer.getInstance().addKickedUser(user, 1);
/* 132 */         this.world.users.kick(user);
/*     */       } 
/*     */     } 
/*     */     
/* 136 */     user.properties.put("requestlastmili", Long.valueOf(System.currentTimeMillis()));
/* 137 */     return filtered;
/*     */   }
/*     */   
/*     */   public void handleRequest(String cmd, String[] params, User user, int fromRoom) {
/* 141 */     SmartFoxServer.log.fine("Recieved request from: " + user.properties.get("username") + " - " + cmd);
/* 142 */     if (user != null && 
/* 143 */       !isRequestFiltered(user, cmd)) {
/* 144 */       if (this.requests.containsKey(cmd)) {
/* 145 */         SmartFoxServer.log.fine("Processing request from: " + user.properties.get("username") + " - " + cmd);
/* 146 */         int access = ((Integer)user.properties.get("access")).intValue();
/* 147 */         if (access <= 0 && !this.allowedRequestsForBannedUsers.contains(cmd)) {
/* 148 */           this.world.send(new String[] { "warning", "Your account is currently disabled. Actions in-game are limited." }, user);
/*     */           
/*     */           return;
/*     */         } 
/*     */         
/*     */         try {
/* 154 */           Class<?> ex = Class.forName(this.requests.get(cmd));
/* 155 */           IRequest request = (IRequest)ex.newInstance();
/*     */           
/* 157 */           if (fromRoom != 1 && fromRoom != 32123 && fromRoom > 0) {
/* 158 */             Room room = this.world.zone.getRoom(fromRoom);
/* 159 */             if (room != null) {
/* 160 */               request.process(params, user, this.world, room);
/*     */             }
/*     */           } else {
/* 163 */             Room room = this.world.zone.getRoom(user.getRoom());
/* 164 */             request.process(params, user, this.world, room);
/*     */           } 
/* 166 */         } catch (ClassNotFoundException var9) {
/* 167 */           SmartFoxServer.log.severe("Class not found:" + var9.getMessage());
/* 168 */         } catch (InstantiationException var10) {
/* 169 */           SmartFoxServer.log.severe("Instantiation error:" + var10.getMessage());
/* 170 */         } catch (IllegalAccessException var11) {
/* 171 */           SmartFoxServer.log.severe("Illegal access error:" + var11.getMessage());
/* 172 */         } catch (NullPointerException var12) {
/* 173 */           SmartFoxServer.log.severe("Null error on " + cmd + " request on line " + var12.getStackTrace()[0].getLineNumber() + ": " + var12.getMessage());
/* 174 */         } catch (RequestException var13) {
/* 175 */           this.world.send(new String[] { var13.getType(), var13.getMessage() }, user);
/*     */         } 
/*     */       } else {
/* 178 */         this.world.send(new String[] { "server", "The action you are trying to execute is not yet implemented. Please contact the development staff if you want it available." }, user);
/*     */         
/* 180 */         SmartFoxServer.log.warning("Unknown request: " + cmd);
/* 181 */         this.world.users.log(user, "Unknown request", "Attempted use unknown request: " + cmd);
/*     */       } 
/*     */     }
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public void handleInternalEvent(InternalEventObject ieo) {
/* 189 */     String event = ieo.getEventName();
/* 190 */     SmartFoxServer.log.fine("System event: " + ieo.getEventName());
/* 191 */     if (event.equals("serverReady")) {
/* 192 */       this.console.start();
/* 193 */     } else if (event.equals("loginRequest")) {
/* 194 */       String user = ieo.getParam("nick").split("~")[1];
/* 195 */       String room = ieo.getParam("pass");
/* 196 */       SocketChannel userObj = (SocketChannel)ieo.getObject("chan");
/* 197 */       SmartFoxServer.log.info("Processing login request from: " + user + ":" + room);
/*     */       
/* 199 */       this.world.users.login(user.toLowerCase(), room, userObj);
/*     */     
/*     */     }
/* 202 */     else if (event.equals("newRoom")) {
/* 203 */       Room user1 = (Room)ieo.getObject("room");
/* 204 */       SmartFoxServer.log.fine("New room created: " + user1.getName());
/*     */     
/*     */     }
/* 207 */     else if (event.equals("userJoin")) {
/* 208 */       Room user1 = (Room)ieo.getObject("room");
/* 209 */       User room1 = (User)ieo.getObject("user");
/* 210 */       JSONObject userObj1 = this.world.users.getProperties(room1, user1);
/* 211 */       JSONObject uJoin1 = new JSONObject();
/* 212 */       uJoin1.put("cmd", "uotls");
/* 213 */       uJoin1.put("o", userObj1);
/* 214 */       uJoin1.put("unm", room1.getName());
/* 215 */       this.world.sendToRoomButOne(uJoin1, room1, user1);
/* 216 */     } else if (event.equals("userExit")) {
/* 217 */       Room user1 = (Room)ieo.getObject("room");
/* 218 */       User room1 = (User)ieo.getObject("user");
/* 219 */       this.world.rooms.exit(user1, room1);
/* 220 */       if (user1.getUserCount() <= 0) {
/* 221 */         this.helper.destroyRoom(this.world.zone, user1.getId());
/*     */       }
/* 223 */     } else if (event.equals("userLost") || event.equals("logOut")) {
/* 224 */       User user2 = (User)ieo.getObject("user");
/* 225 */       Room room2 = this.world.zone.getRoom(user2.getRoom());
/* 226 */       if (room2 != null) {
/* 227 */         this.world.rooms.exit(room2, user2);
/* 228 */         room2.removeUser(user2, true, true);
/* 229 */         if (room2.getUserCount() <= 0) {
/* 230 */           this.helper.destroyRoom(this.world.zone, room2.getId());
/*     */         }
/*     */       } 
/*     */       
/* 234 */       this.world.users.lost(user2);
/* 235 */       this.world.db.getJdbc().run("UPDATE servers SET Count = ? WHERE Name = ?", new Object[] { Integer.valueOf(this.world.zone.getUserCount()), ConfigData.SERVER_NAME });
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   public void kickMaliciousClient(SocketChannel chan) {
/* 243 */     SmartFoxServer.getInstance().lostConnection(chan);
/*     */   }
/*     */ 
/*     */   
/*     */   public void destroy() {
/* 248 */     this.console.stop();
/* 249 */     this.world.db.getJdbc().run("UPDATE servers SET Online = 0 WHERE Name = ?", new Object[] { ConfigData.SERVER_NAME });
/* 250 */     this.world.destroy();
/* 251 */     SmartFoxServer.log.info("pie destroyed");
/*     */   }
/*     */ }


/* Location:              C:\Users\ClasA\Desktop\SacredAQ - Reborn\SacredAQ Reborn\SacredAQ_Full\Emulator\Server\javaExtensions\!\pie\pie.class
 * Java compiler version: 8 (52.0)
 * JD-Core Version:       1.1.3
 */