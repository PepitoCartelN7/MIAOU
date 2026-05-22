#  Copyright (C) 2026  Louis-Clément Olivier, John Malkovitche, Tom Gutierrez, Laérian Bontinck

#  This program is free software: you can redistribute it and/or modify
#  it under the terms of the GNU General Public License as published by
#  the Free Software Foundation, either version 3 of the License, or
#  (at your option) any later version

#  This program is distributed in the hope that it will be useful,
#  but WITHOUT ANY WARRANTY; without even the implied warranty of
#  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
#  GNU General Public License for more details

#  You should have received a copy of the GNU General Public License
#  along with this program.  If not, see <https://www.gnu.org/licenses/>.



import RPi.GPIO as GPIO
import subprocess
import time
import sys, os
#import git


path = os.path.dirname(sys.argv[0])
os.chdir(path+"/../")
#g = git.cmd.Git("./../")
#g.pull()

portcapteur = 18
GPIO.setmode(GPIO.BCM)
GPIO.setup(portcapteur,GPIO.IN,pull_up_down = GPIO.PUD_UP)
allume = False
proc = subprocess.Popen("make compile", shell=True)
proc.wait()
print("fin compilation")
proc = subprocess.Popen("bash ./src/miaoudeur.sh -i", shell="True")
proc.wait()
pid = 0;
while True:
    if (GPIO.input(portcapteur)==0 and allume):
        print("detection fermeture")
        proc = subprocess.Popen("killall java", shell=True)
        proc = subprocess.Popen("bash ./src/miaoudeur.sh -c", shell="True")
        allume = False

    elif (not allume and GPIO.input(portcapteur)==1):
        allume = True
        proc = subprocess.Popen("make run", shell=True)
        print("detection ouverture")
    time.sleep(1)
