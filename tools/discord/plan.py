"""What the Discord server looks like: roles, channels, texts. setup.py builds it. Change something here and run it again: it edits what is there."""
SITE='https://skyblockprogression.com'; MODS=SITE+'/mods'
SHEET='https://docs.google.com/spreadsheets/d/e/2PACX-1vRkAkY3NB1yrhnp-xzoA4Wu1W6L0ruYWtpT7miohx8UXFZmCWfiHgPWXQPcVrgOYBVngck1cIX66Z8T/pubhtml'
NAME='Skyblock Progression'
ZIP='https://github.com/SakiraBlossom/skyblock-progression-mod/releases/download/beta-2.1/Skyblock-Progression-Mods-for-%s.zip'      # the newest beta
ABOUT='The website and mods for Hypixel SkyBlock Ironman, and the people who give its characters a voice. Fan-made.'
GOLD,MINT,GREEN,PINK,BLUE,VIOLET=0xffc64a,0x8fe0d0,0x7edb76,0xff6b80,0x7cc6ff,0xc3a2ff
# name, color, shown apart in the member list, can be picked by everyone when they join
ROLES=[('Owner',GOLD,True,False),('Voice actor',MINT,True,False),('Mod tester',GREEN,True,False),('Mod news',PINK,False,True),('Voices',VIOLET,False,True),('Party',BLUE,False,True)]
OPEN,READ,HIDDEN='open','read','hidden'      # everyone writes / only the owner writes / only the owner sees it
# category -> (name, kind, who, topic, tags)
CHANNELS=[
 ('Start',[
  ('welcome','text',READ,'Start here.',[]),
  ('rules','text',READ,'Short and simple.',[]),
  ('news','news',READ,'New versions and news about the website, the mods and the voices.',[])]),
 ('Mods and website',[
  ('downloads','text',READ,'Where you get the mods.',[]),
  ('ideas','forum',OPEN,'**One idea per post.** Say what it should do and why it helps you. A picture or a quick drawing is great.\n\nLook first if somebody already had the same idea, then like that one.',['Mods','Website','Planned','Done']),
  ('bugs','forum',OPEN,'**One bug per post.** Please write:\n1. Which mod or which page\n2. What you did and what happened\n3. Your Minecraft version\n\nA picture helps a lot. If the game crashed, add the crash report.',['GUI','Chart','Tracker','QOL','Secrets','Optimizations','Website','Fixed']),
  ('screenshots','text',OPEN,'Show your island, your themes and your drops.',[])]),
 ('Voices',[
  ('how-to-join','text',READ,'How to give a SkyBlock character your voice.',[]),
  ('auditions','forum',OPEN,'**One character per post.** Use the name of the character as the title and add your recording of one of their lines.\n\nIt does not have to be perfect, and a phone is fine. Be nice to each other: tips only if somebody asks for them.\n\nYou have to be 16 or older to join. Under 18? Ask your parents first. Only your own voice, no AI voices.',['Character','Minion','Partner wanted','Chosen']),
  ('characters-taken','text',READ,'Who speaks whom.',[])]),
 ('Talk',[
  ('chat','text',OPEN,'About everything.',[]),
  ('find-a-party','text',OPEN,'Dungeons, slayers, Kuudra: say what you want to do and which level you are.',[]),
  ('Recording room','voice',OPEN,None,[])]),
 ('Staff',[('staff','text',HIDDEN,'Only for the owner. Discord sends its own notices here.',[])]),
]
def link(t,u): return dict(type=2,style=5,label=t,url=u)
def row(*b): return [dict(type=1,components=list(b))]
E=lambda title,text,color=GOLD,image=None,fields=(): dict({'title':title,'description':text,'color':color},**({'image':{'url':'attachment://%s.png'%image}} if image else {}),**({'fields':[dict(name=n,value=v,inline=False) for n,v in fields]} if fields else {}))
# {#name} becomes a link to that channel. Each entry: (channel, [message, ...]); a message has embeds, buttons and pictures from art/
MESSAGES=[
 ('welcome',[dict(files=['welcome'],embeds=[E('Welcome!','This is the home of the Skyblock Progression website and mods, and of everyone who gives the SkyBlock characters a voice.',GOLD,'welcome',[
   ('Want to be a voice?','Go to {#how-to-join}. You need no experience.'),
   ('Want the mods?','The beta is out! Get it in {#downloads}. {#news} tells you when there is a new version.'),
   ('Found a bug or have an idea?','Make a post in {#bugs} or {#ideas}.'),
   ('Just here to talk?','Say hi in {#chat}, or look for people in {#find-a-party}.')])],buttons=row(link('Website',SITE),link('The mods',MODS),link('List of characters',SHEET)))]),
 ('rules',[dict(files=['rules'],embeds=[E('The rules','\n'.join('**%d.** %s'%(n,t) for n,t in enumerate([
   'Be kind. No insults, no hate, no drama.',
   'No spam, no ads, and no invites to other servers.',
   'Keep it safe for everyone: nothing sexual, nothing gory.',
   'Private things stay private, yours and those of others.',
   'Never send programs, and never run one that somebody sends you. The mods only come from {#downloads}.',
   'No cheats or macros, and no selling of coins or accounts.',
   'Only your own voice. No AI voices and no recordings of other people.',
   "Discord's own rules count here too, and so do Hypixel's when you play."],1))+'\n\nBreak a rule and your message goes, break it again and you go.',VIOLET,'rules')]),
   dict(embeds=[dict(description='This is a fan project. It is not made by Hypixel or Mojang, and nobody here works for them.',color=VIOLET)])]),
 ('downloads',[dict(files=['mods'],embeds=[E('The mods','**Beta 2.1 is out!** Take the button with your Minecraft version. The one for 26.4 also works for 26.4.1.',PINK,'mods',[
   ('How to install','1. Make a Fabric profile for your version (Java Edition) and add Fabric API.\n2. Unpack the zip and put the mods into the "mods" folder of that profile. All six, or only the ones you like.\n3. Start the game and join Hypixel SkyBlock.'),
   ('Good to know','It is a beta, so things can still be wrong. Tell us in {#bugs}. The mods are free and fan-made, and you use them at your own risk, like every mod on Hypixel.')])],
   buttons=row(link('For 26.4',ZIP%'26.4'),link('For 26.3',ZIP%'26.3'),link('For 26.2',ZIP%'26.2'),link('What the mods do',MODS)))]),
 ('how-to-join',[dict(files=['voices'],embeds=[E('Voices wanted','We are making a free mod that gives the people of SkyBlock real voices. It is unpaid and just for fun.',MINT,'voices',[
   ('1. Pick somebody','Open the list. The tab "Characters" shows who is still free, and "Rows" says where their lines are. Or be a minion: they have their own tab.'),
   ('2. Record one line','A quiet room and a phone are enough. No music, no effects.'),
   ('3. Post it','Make a post in {#auditions}. Its title is the name of the character.'),
   ('4. Get your lines','When it fits, you get the role "Voice actor" and your name stands behind the character. Then record the rest whenever you have time and add the files to your post.')])],buttons=row(link('Open the list',SHEET))),
   dict(embeds=[E('Good to know','**Your voice stays yours.** You get credit under any name you like. You can stop at any time, and then your voice comes out of the mod. It is never used for AI.\n\n**Files:** one for each line, WAV is best, MP3 is okay. The list shows the name for each file.\n\n**Age:** 16 or older. Under 18? Ask your parents first.',MINT)])]),
 ('characters-taken',[dict(embeds=[E('Who speaks whom','{taken}',MINT)],buttons=row(link('Open the list',SHEET)))]),
 ('news',[dict(embeds=[E('The server is open!','You can already see what the mods do on the website, and the auditions for the voices are open: {#how-to-join}',GOLD)],buttons=row(link('The mods',MODS)))]),
]
QUESTION=dict(title='What brings you here?',options=[ # title, text, emoji, role, channels it leads to
 ('The mods','Get a ping when there is a new version','🧰','Mod news',['news','downloads','bugs']),
 ('The voices','I want to be a voice, or hear them','🎙️','Voices',['how-to-join','auditions']),
 ('Playing together','Find people for dungeons and slayers','⚔️','Party',['find-a-party'])])
